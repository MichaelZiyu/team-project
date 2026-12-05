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
 * bullets, reaches it. It darts about: every while it picks a place and flies there fast, or
 * hangs where it is. Once it sees a player, it picks places around them, and spits a web at them
 * when it hangs near enough; the web goes after them and binds them if it hits.
 */
public class Bat extends Mob {
    private static final long serialVersionUID = 1L;

    private static final String SHOOT = "shoot";

    /** How many ticks before it picks where to fly next. */
    private transient int decideTicks;

    /** Where it flies to, in world pixels; null while it hangs where it is. */
    private transient double[] destination;

    public Bat(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.BAT_HP,
                GameSettings.BAT_ATTACK,
                1,
                GameSettings.BAT_FLYING_SPEED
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
        if (destination != null && walkTo(destination[0], destination[1])) {
            destination = null; // There: it hangs, and may spit.
        }
        if (destination == null) {
            stand();
            if (canAttack() && isNear(player, GameSettings.BAT_SHOOT_RANGE)
                    && stateManager.canAct()) {
                spit(player);
            }
        }
    }

    /**
     * Picks where to fly next. Seeing a player, it hangs to spit if it is near enough and ready
     * to, and otherwise picks a place around them; seeing none, it may roam a little.
     */
    private void decide(InteractiveEntity player) {
        if (isNear(player, GameSettings.BAT_SIGHT_RANGE)) {
            if (canAttack() && isNear(player, GameSettings.BAT_SHOOT_RANGE)) {
                destination = null;
            } else {
                destination = around(player.getLocation(), GameSettings.BAT_CIRCLE_RANGE);
            }
        } else if (Math.random() < 0.5) {
            destination = around(getLocation(), Math.random() * GameSettings.BAT_ROAM_DISTANCE);
        } else {
            destination = null;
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
