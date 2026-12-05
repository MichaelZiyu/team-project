package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Sound;
import game.interactor.gameModel.bullets.BulletType;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.Attack;
import game.interactor.interactions.TouchAttack;
import game.settings.GameSettings;

/**
 * A bat. It flies, out of reach of blows from the ground: only what flies, such as the staff's
 * bullets, reaches it. It never glides about: every {@link GameSettings#BAT_DECIDE_TICKS} it
 * chooses either to hang where it is or to dart, fast, to a new place, and stays there until it
 * chooses again. Seeing a player, it darts to places around them, neither near nor far; hanging
 * within reach of them, it spits a web at them, which goes after them and binds them if it hits.
 * It cannot move while it spits.
 */
public class Bat extends Mob {
    private static final long serialVersionUID = 1L;

    private static final String SHOOT = "shoot";

    /** How many ticks before it chooses again. */
    private transient int decideTicks;

    /** Where it darts to, in world pixels; null while it hangs where it is. */
    private transient double[] destination;

    public Bat(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.BAT_HP,
                GameSettings.BAT_ATTACK,
                1,
                GameSettings.BAT_DART_SPEED
        ), id, textureLoader);
    }

    @Override
    public EntityType getType() {
        return EntityType.BAT;
    }

    @Override
    public void act(InteractiveEntity player) {
        if (decideTicks > 0) {
            decideTicks--;
        } else {
            decide(player);
            decideTicks = GameSettings.BAT_DECIDE_TICKS;
        }
        if (!stateManager.canAct()) {
            stand(); // Spitting, or stunned: it stays put.
            return;
        }
        if (destination != null) {
            if (!walkTo(destination[0], destination[1])) {
                return; // Darting: it spits only once there.
            }
            destination = null;
        }
        stand();
        if (canAttack() && isNear(player, GameSettings.BAT_SHOOT_RANGE)) {
            spit(player);
        }
    }

    /**
     * Chooses to hang where it is, or where to dart to: around a player it sees, neither near
     * them nor far; seeing none, a little way from where it is.
     */
    private void decide(InteractiveEntity player) {
        if (Math.random() < GameSettings.BAT_REST_CHANCE) {
            destination = null;
        } else if (isNear(player, GameSettings.BAT_SIGHT_RANGE)) {
            destination = around(player.getLocation(), GameSettings.BAT_KEEP_NEAR
                    + Math.random() * (GameSettings.BAT_KEEP_FAR - GameSettings.BAT_KEEP_NEAR));
        } else {
            destination = around(getLocation(), Math.random() * GameSettings.BAT_ROAM_DISTANCE);
        }
    }

    /** Returns a place a distance from another, any way round it. */
    private static double[] around(double[] place, double distance) {
        double angle = Math.random() * 2 * Math.PI;
        return new double[]{
                place[0] + Math.cos(angle) * distance, place[1] + Math.sin(angle) * distance};
    }

    private void spit(InteractiveEntity player) {
        face(player);
        stateManager.perform(stateManager.facing(SHOOT));
        shoot(BulletType.WEB, player, 0.5);
        makeSound(Sound.BAT_SHOOT);
        startCooldown();
    }

    /**
     * About how far it goes in a tick, on average, darting around a player: it darts as often as
     * it does not hang, about as far as between two places around them, which is 4 / pi times
     * how far from them they are.
     */
    @Override
    public double getAverageSpeed() {
        double around = (GameSettings.BAT_KEEP_NEAR + GameSettings.BAT_KEEP_FAR) / 2.0;
        double dart = 4 / Math.PI * around;
        return (1 - GameSettings.BAT_REST_CHANCE) * dart / GameSettings.BAT_DECIDE_TICKS;
    }

    @Override
    protected double getHoverHeight() {
        return GameSettings.BAT_HOVER_HEIGHT;
    }

    @Override
    protected int getAttackCooldown() {
        return GameSettings.BAT_ATTACK_COOLDOWN;
    }

    /** Its web is what hurts; this, never used, does nothing. */
    @Override
    protected Attack getAttack() {
        return new TouchAttack(0, 0, 0);
    }

    @Override
    public int getWidth() {
        return GameSettings.BAT_WIDTH;
    }

    @Override
    public int getHeight() {
        return GameSettings.BAT_HEIGHT;
    }

    @Override
    public void loadTexture() {
        stateManager.loadTexture("textures/mobs/bat", getWidth(), getHeight());
    }

    @Override
    public int getDefense() {
        return GameSettings.BAT_DEFENSE;
    }

    @Override
    public int getMagicResist() {
        return GameSettings.BAT_MAGIC_RESIST;
    }
}
