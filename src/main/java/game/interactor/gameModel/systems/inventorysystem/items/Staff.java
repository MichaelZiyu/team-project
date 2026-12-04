package game.interactor.gameModel.systems.inventorysystem.items;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Sound;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.bullets.BulletType;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.interactions.Attack;
import game.interactor.interactions.SummonAttack;
import game.interactor.outputData.commands.SummonCommand;
import game.interactor.outputData.commands.SystemCommand;
import game.settings.GameSettings;

import java.awt.geom.Rectangle2D;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * A staff, charged and aimed while the key is held, which summons a bullet when let go of once it
 * is charged. Its user can keep the charge in it instead: then its crystal glows, and it strikes
 * those close by with the bullet's explosion, which uses the charge up.
 */
public final class Staff extends Weapon {

    /** Names the animations of striking with a charged staff. */
    private static final String CHARGED = "chargedstaff";

    /** Whose staffs are charged, as everyone shares this object. */
    private final Set<Entity> charged = Collections.newSetFromMap(new WeakHashMap<>());

    private Texture chargedTexture;

    public Staff() {
        super(Sound.PUNCH,
                GameSettings.ARCANE_PULSE_DAMAGE,
                GameSettings.CHARGED_STAFF_RANGE,
                GameSettings.ARCANE_PULSE_KNOCKBACK);
    }

    @Override
    public void loadTexture(LoadTextureBoundary loader) {
        super.loadTexture(loader);
        chargedTexture = loader.loadTexture(
                getTexturePath() + "/charged", GameSettings.ITEM_SIZE, GameSettings.ITEM_SIZE);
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

    @Override
    public void use(Entity user) {
        if (charged.contains(user)) {
            swing(user, CHARGED);
        } else if (user.startCharging(
                getName(), GameSettings.STAFF_CHARGE_TICKS, GameSettings.STAFF_LOCK_RANGE,
                () -> user.makeSound(Sound.STAFF_CHARGED))) {
            user.makeSound(Sound.STAFF_CHARGE);
        }
    }

    /** Strikes with a charged staff, which loses its charge if it hits anyone. */
    @Override
    protected void strike(Entity user) {
        Attack explosion = new SummonAttack(BulletType.ARCANE_PULSE, getRange());
        attack(user, (attacker, direction, targets) -> {
            List<? extends SystemCommand> summoned = explosion.hit(attacker, direction, targets);
            if (!summoned.isEmpty()) {
                charged.remove(user);
            }
            return summoned;
        });
    }

    @Override
    public void release(Entity user) {
        double[] aim = user.getStateMachine().getAim();
        if (user.getStateMachine().releaseCharge()) {
            user.makeSound(Sound.STAFF_FIRE);
            Rectangle2D body = user.getBox();
            InteractiveSystem.announce(new SummonCommand(
                    BulletType.ARCANE_PULSE, user.getId(),
                    body.getCenterX(), body.getCenterY(), aim[0], aim[1]));
        }
    }

    /** Keeps the charge in the staff, if it is being held charged. */
    @Override
    public void transform(Entity user) {
        if (user.getStateMachine().isCharged()) {
            user.getStateMachine().cancelCharge();
            charged.add(user);
            user.makeSound(Sound.STAFF_TRANSFORM);
        }
    }
}
