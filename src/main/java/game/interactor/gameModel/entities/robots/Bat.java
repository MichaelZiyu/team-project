package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.combat.bullets.BulletType;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.Attack;
import game.interactor.interactions.TouchAttack;
import game.interactor.gameModel.core.GameSettings;

/**
 * A bat. It flies, out of reach of blows from the ground: only what flies, such as the staff's
 * bullets, reaches it. It never glides about: every {@link GameSettings#BAT_DECIDE_TICKS} it
 * chooses either to hang where it is or to dart, fast, to a new place at least {@link
 * GameSettings#BAT_MIN_DART} away, and stays there until it chooses again. Seeing a player, it
 * darts to places around them, neither near nor far; hanging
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
     * Chooses to hang where it is, or where to dart to, always far enough to be worth it: around
     * a player it sees, neither near them nor far; seeing none, some way from where it is.
     */
    private void decide(InteractiveEntity player) {
        if (Math.random() < GameSettings.BAT_REST_CHANCE) {
            destination = null;
        } else if (isNear(player, GameSettings.BAT_SIGHT_RANGE)) {
            destination = aroundPlayer(getLocation(), player.getLocation());
        } else {
            destination = around(getLocation(), GameSettings.BAT_MIN_DART + Math.random()
                    * (GameSettings.BAT_ROAM_DISTANCE - GameSettings.BAT_MIN_DART));
        }
    }

    /**
     * Returns a place around a player, neither near them nor far, at least {@link
     * GameSettings#BAT_MIN_DART} from where the bat is. There always is one: the far side of the
     * player is farther still.
     */
    private static double[] aroundPlayer(double[] bat, double[] player) {
        for (int tries = 0; tries < 32; tries++) {
            double[] place = around(player, GameSettings.BAT_KEEP_NEAR
                    + Math.random() * (GameSettings.BAT_KEEP_FAR - GameSettings.BAT_KEEP_NEAR));
            if (Math.hypot(place[0] - bat[0], place[1] - bat[1]) >= GameSettings.BAT_MIN_DART) {
                return place;
            }
        }
        // Unlucky every time: straight across the player, as far out as it keeps.
        double dx = player[0] - bat[0];
        double dy = player[1] - bat[1];
        double length = Math.hypot(dx, dy);
        double[] way = length == 0 ? new double[]{1, 0} : new double[]{dx / length, dy / length};
        return new double[]{player[0] + way[0] * GameSettings.BAT_KEEP_FAR,
                player[1] + way[1] * GameSettings.BAT_KEEP_FAR};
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
     * it does not hang, as far, on average, as between two places around them at least {@link
     * GameSettings#BAT_MIN_DART} apart.
     */
    @Override
    public double getAverageSpeed() {
        return (1 - GameSettings.BAT_REST_CHANCE) * averageDart() / GameSettings.BAT_DECIDE_TICKS;
    }

    /**
     * Returns how far apart two places around a player it darts between are, on average, if they
     * are at least {@link GameSettings#BAT_MIN_DART} apart: summed over an even spread of them.
     */
    private static double averageDart() {
        int steps = 24;
        double total = 0;
        int counted = 0;
        for (int r1 = 0; r1 < steps; r1++) {
            for (int r2 = 0; r2 < steps; r2++) {
                for (int a = 0; a < steps; a++) {
                    double from = keptAt((r1 + 0.5) / steps);
                    double to = keptAt((r2 + 0.5) / steps);
                    double angle = 2 * Math.PI * (a + 0.5) / steps;
                    double apart = Math.sqrt(from * from + to * to
                            - 2 * from * to * Math.cos(angle));
                    if (apart >= GameSettings.BAT_MIN_DART) {
                        total += apart;
                        counted++;
                    }
                }
            }
        }
        return total / counted;
    }

    /** Returns how far from a player it keeps, a share of the way from nearest to farthest. */
    private static double keptAt(double share) {
        return GameSettings.BAT_KEEP_NEAR
                + share * (GameSettings.BAT_KEEP_FAR - GameSettings.BAT_KEEP_NEAR);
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
