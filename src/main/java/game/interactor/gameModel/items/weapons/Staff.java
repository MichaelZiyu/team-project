package game.interactor.gameModel.items.weapons;

import game.interactor.gameModel.combat.DamageType;
import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.combat.bullets.BulletType;
import game.interactor.gameModel.entities.ChargeSpec;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.Attack;
import game.interactor.interactions.SummonAttack;
import game.interactor.outputData.commands.SummonCommand;
import game.interactor.outputData.commands.SystemCommand;
import game.interactor.gameModel.core.GameSettings;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * A staff, which summons a bullet once charged and let go of: it homes in on the enemy it was
 * aimed at. Its user can keep the charge in it instead: then its crystal glows, and it strikes
 * those close by with a burst twice as strong as the bullet's explosion, which uses the charge
 * up. Its user can also let the kept charge go.
 */
public final class Staff extends ChargedWeapon {

    /** Names the animations of striking with a charged staff. */
    private static final String CHARGED = "chargedstaff";

    private static final ChargeSpec CHARGE = new ChargeSpec(
            GameSettings.STAFF_CHARGE_TICKS, GameSettings.STAFF_CHARGE_WALKING_SHARE,
            GameSettings.STAFF_LOCK_RANGE, true);

    /** Whose staffs are charged, as everyone shares this object. */
    private final Set<Entity> charged = Collections.newSetFromMap(new WeakHashMap<>());

    private Texture chargedTexture;

    public Staff() {
        super(Sound.PUNCH,
                GameSettings.ARCANE_PULSE_DAMAGE,
                GameSettings.CHARGED_STAFF_RANGE,
                GameSettings.ARCANE_PULSE_KNOCKBACK,
                GameSettings.STAFF_ATTACK_INTERVAL,
                CHARGE);
    }

    @Override
    public void loadTexture(LoadTextureBoundary loader) {
        super.loadTexture(loader);
        chargedTexture = loader.loadTexture(
                getTexturePath() + "/charged", GameSettings.ITEM_SIZE, GameSettings.ITEM_SIZE);
    }

    /** Its bullet's explosion is magic. */
    @Override
    public DamageType getDamageType() {
        return DamageType.MAGIC;
    }

    @Override
    public void tick() {
        super.tick();
        if (chargedTexture != null) {
            chargedTexture.tick();
        }
    }

    @Override
    public Texture getTexture(Entity user) {
        return charged.contains(user) ? chargedTexture : super.getTexture(user);
    }

    /** Strikes with the charge kept in it, if there is one; otherwise starts charging it. */
    @Override
    protected void wield(Entity user) {
        if (charged.contains(user)) {
            swing(user, CHARGED);
        } else if (startCharging(user, () -> user.makeSound(Sound.STAFF_CHARGED))) {
            user.makeSound(Sound.STAFF_CHARGE);
        }
    }

    /** Held down, a staff with a charge kept in it strikes again once it can. */
    @Override
    public boolean isUsedRepeatedly() {
        return true;
    }

    /** Strikes with a charged staff, which loses its charge if it hits anyone. */
    @Override
    protected void strike(Entity user) {
        Attack explosion = new SummonAttack(BulletType.ARCANE_BURST, getRange());
        attack(user, (attacker, direction, targets) -> {
            List<? extends SystemCommand> summoned = explosion.hit(attacker, direction, targets);
            if (!summoned.isEmpty()) {
                charged.remove(user);
            }
            return summoned;
        });
    }

    @Override
    protected void fire(Entity user, double x, double y, double[] way, InteractiveEntity target) {
        user.makeSound(Sound.STAFF_FIRE);
        InteractiveSystem.announce(new SummonCommand(BulletType.ARCANE_PULSE, user.getId(),
                x, y, way[0], way[1], 0, target == null ? null : target.getId()));
    }

    /**
     * Keeps the charge in the staff, if it is being held charged; or lets a charge kept in it go,
     * so that the key charges it anew.
     */
    @Override
    public void transform(Entity user) {
        if (user.getStateMachine().isCharged()) {
            user.getStateMachine().cancelCharge();
            charged.add(user);
            user.makeSound(Sound.STAFF_TRANSFORM);
        } else if (charged.remove(user)) {
            user.makeSound(Sound.STAFF_TRANSFORM);
        }
    }
}
