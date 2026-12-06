package game.interactor.gameModel.items.weapons;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.Vectors;
import game.interactor.gameModel.combat.bullets.Bullet;
import game.interactor.gameModel.combat.bullets.BulletType;
import game.interactor.gameModel.entities.ChargeSpec;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.CutCommand;
import game.interactor.outputData.commands.SummonCommand;
import game.settings.GameSettings;
import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * A fire spear, thrown once charged and let go of. Thrown, it sticks in the ground where it
 * comes down; pressing the key again calls it back, wherever its user is. It can be thrown again
 * a while after it is back in hand.
 */
public final class Spear extends ChargedWeapon {

    /** How long after a throw before its spear must be seen in the air. */
    private static final int SUMMONING_TICKS = 3;

    private static final ChargeSpec CHARGE = new ChargeSpec(
            GameSettings.SPEAR_CHARGE_TICKS, GameSettings.SPEAR_CHARGE_WALKING_SHARE,
            GameSettings.SPEAR_LOCK_RANGE, true);

    private Texture thrownTexture;

    /** How many ticks ago each user still without their spear threw it. */
    private final Map<Entity, Integer> thrown = new WeakHashMap<>();

    public Spear() {
        super(Sound.SPEAR_THROW, GameSettings.SPEAR_DAMAGE, GameSettings.SPEAR_RANGE,
                GameSettings.SPEAR_KNOCKBACK, GameSettings.SPEAR_ATTACK_INTERVAL, CHARGE);
    }

    @Override
    public void loadTexture(LoadTextureBoundary loader) {
        super.loadTexture(loader);
        thrownTexture = loader.loadTexture(
                getTexturePath() + "/thrown", GameSettings.ITEM_SIZE, GameSettings.ITEM_SIZE);
    }

    /** Its slot shows it gone while it is out of its user's hand. */
    @Override
    public Texture getTexture(Entity user) {
        return thrown.containsKey(user) && thrownTexture != null
                ? thrownTexture : super.getTexture(user);
    }

    @Override
    public void tick() {
        super.tick();
        for (Entity user : new HashMap<>(thrown).keySet()) {
            int ticks = thrown.merge(user, 1, Integer::sum);
            if (ticks > SUMMONING_TICKS && findSpear(user, null).isEmpty()) {
                thrown.remove(user); // Back in hand.
                cooldowns.start(user, getAttackInterval());
            }
        }
    }

    /** Its spear can be called back from anywhere; it is charged in the air only as others are. */
    @Override
    protected boolean usableInAir(Entity user) {
        return super.usableInAir(user) || findSpear(user, BulletType.SPEAR).isPresent();
    }

    /** Calls the spear back if it is out; otherwise starts aiming it, if it is ready. */
    @Override
    protected void wield(Entity user) {
        Optional<Bullet> out = findSpear(user, BulletType.SPEAR);
        if (out.isPresent()) {
            recall(user, out.get());
        } else if (!thrown.containsKey(user)) {
            startCharging(user, () -> user.makeSound(Sound.SPEAR_CHARGED));
        }
    }

    /** Throws it straight at the enemy it is aimed at, or the way it is aimed. */
    @Override
    protected void fire(Entity user, double x, double y, double[] way, InteractiveEntity target) {
        user.makeSound(Sound.SPEAR_THROW);
        InteractiveSystem.announce(
                new SummonCommand(BulletType.SPEAR, user.getId(), x, y, way[0], way[1]));
        thrown.put(user, 0);
    }

    @Override
    protected void strike(Entity user) {
        // It is only ever thrown.
    }

    /** Pulls the spear out of the ground, or out of the air, back to its user. */
    private void recall(Entity user, Bullet spear) {
        double[] at = spear.getLocation();
        Rectangle2D body = user.getSeenBox();
        double[] way = Vectors.unit(at[0], at[1], body.getCenterX(), body.getCenterY());
        user.makeSound(Sound.SPEAR_RECALL);
        InteractiveSystem.announce(new CutCommand(user.getId(), at[0], at[1]));
        InteractiveSystem.announce(new SummonCommand(BulletType.RETURNING_SPEAR, user.getId(),
                at[0], at[1], way[0], way[1]));
    }

    /**
     * Returns a user's spear that is out of their hand.
     *
     * @param kind thrown, or called back; null for either
     */
    private static Optional<Bullet> findSpear(Entity user, BulletType kind) {
        return InteractiveSystem.getBullets().stream()
                .filter(bullet -> bullet.getOwner() == user && !bullet.isOver())
                .filter(bullet -> kind == null
                        ? bullet.getType() == BulletType.SPEAR
                                || bullet.getType() == BulletType.RETURNING_SPEAR
                        : bullet.getType() == kind)
                .findFirst();
    }
}
