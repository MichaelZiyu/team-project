package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.Attack;
import game.interactor.interactions.TouchAttack;
import game.settings.GameSettings;

/**
 * A slime: it moves only by hopping, after a player it sees or anywhere, and hurts whoever it
 * touches, without showing an attack. Killed while it is not stunned, a big one splits into small
 * ones ({@link SmallSlime}).
 */
public class Slime extends Mob {
    private static final long serialVersionUID = 1L;

    /** How many ticks a hop is in the air, as high as a jump goes. */
    static final double AIR_TICKS = 2 * GameSettings.JUMP_SPEED / GameSettings.GRAVITY;

    /** How many ticks it rests on the ground between hops, so that they start as far apart as set. */
    static final int REST_TICKS = (int) Math.round(GameSettings.SLIME_HOP_TICKS - AIR_TICKS);

    /** How many ticks it waits before it hops again. */
    private transient int restTicks = REST_TICKS;

    /** Whether it was in the air last tick, to know when it lands. */
    private transient boolean airborne;

    /** Whether it has split already, so that it does so once. */
    private transient boolean split;

    public Slime(String id, LoadTextureBoundary textureLoader) {
        this(GameSettings.SLIME_HP, GameSettings.SLIME_HOP_DISTANCE, id, textureLoader);
    }

    /**
     * Creates a slime of a size.
     *
     * @param hp its hp
     * @param hopDistance how far one hop takes it, in pixels
     */
    protected Slime(int hp, double hopDistance, String id, LoadTextureBoundary textureLoader) {
        // It moves only while in the air, so as fast as covers the distance in a hop.
        super(new EntityStats(hp, GameSettings.SLIME_ATTACK, 1, hopDistance / AIR_TICKS),
                id, textureLoader);
    }

    @Override
    public EntityType getType() {
        return EntityType.SLIME;
    }

    @Override
    public void act(InteractiveEntity player) {
        if (canAttack() && player.isCollidable()
                && gapTo(player) <= GameSettings.SLIME_TOUCH_RANGE) {
            makeSound(Sound.SLIME_LAND);
            strike();
            startCooldown();
        }
        if (!isOnGround()) {
            airborne = true;
            return; // It keeps going the way it hopped until it lands.
        }
        if (airborne) {
            airborne = false;
            stand();
            makeSound(Sound.SLIME_LAND);
            restTicks = REST_TICKS;
        }
        stand();
        if (restTicks > 0) {
            restTicks--;
            return;
        }
        if (isNear(player, GameSettings.SLIME_SIGHT_RANGE)) {
            walkTowards(player);
        } else if (Math.random() < 0.5) {
            walkTowardsAngle(Math.random() * 2 * Math.PI);
        } else {
            restTicks = REST_TICKS; // Rests a while longer.
            return;
        }
        jump();
    }

    /**
     * Splits into small slimes where it dies, unless it was stunned. Only the computer that
     * decides about it does so; the others are told about the small slimes.
     */
    @Override
    public void updateDead() {
        super.updateDead();
        if (isDead() && !split && isLocal() && !stateManager.isStunned()) {
            split = true;
            splitIntoSmallSlimes();
        }
    }

    /** Brings the slimes it splits into into the world: none, unless it is big. */
    protected void splitIntoSmallSlimes() {
        makeSound(Sound.SLIME_SPLIT);
        bear(EntityType.SMALL_SLIME, GameSettings.SLIME_SPLIT_COUNT, getWidth());
    }

    /** One hop's distance every time it hops. */
    @Override
    public double getAverageSpeed() {
        return stats.getWalkingSpeed() * AIR_TICKS / GameSettings.SLIME_HOP_TICKS;
    }

    @Override
    protected Sound getJumpSound() {
        return Sound.SLIME_HOP;
    }

    @Override
    protected Sound getStepSound() {
        return null;
    }

    @Override
    protected int getAttackCooldown() {
        return GameSettings.SLIME_ATTACK_COOLDOWN;
    }

    @Override
    protected Attack getAttack() {
        return new TouchAttack(stats.getAttack(), GameSettings.SLIME_TOUCH_RANGE, 0);
    }

    @Override
    public int getWidth() {
        return GameSettings.SLIME_WIDTH;
    }

    @Override
    public int getHeight() {
        return GameSettings.SLIME_HEIGHT;
    }

    @Override
    public void loadTexture() {
        stateManager.loadTexture("textures/mobs/slime", getWidth(), getHeight());
    }

    @Override
    public int getDefense() {
        return GameSettings.SLIME_DEFENSE;
    }

    @Override
    public int getMagicResist() {
        return GameSettings.SLIME_MAGIC_RESIST;
    }
}
