package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.combat.bullets.BulletType;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.Attack;
import game.interactor.interactions.SplashAttack;
import game.settings.GameSettings;

/**
 * A stone colossus overgrown with moss, a quiet guardian: slow, and so heavy that blows hardly
 * move it. Close to a player, it raises its fists, rooted, then slams the ground, hurting everyone
 * around where they land alike; from afar, now and then it throws a rock, which stuns.
 */
public class Golem extends Mob {
    private static final long serialVersionUID = 1L;

    private static final String WINDUP = "windup";
    private static final String SLAM = "slam";
    private static final String THROW = "throw";

    private enum Command {
        RELAX,
        TRACK,
        WINDUP,
        THROW
    }

    private transient Command command = Command.RELAX;

    /** How many ticks are left until it may throw again. */
    private transient int throwCooldown = GameSettings.GOLEM_THROW_COOLDOWN / 2;

    public Golem(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.GOLEM_HP,
                GameSettings.GOLEM_ATTACK,
                1,
                GameSettings.GOLEM_WALKING_SPEED
        ), id, textureLoader);
    }

    @Override
    public EntityType getType() {
        return EntityType.GOLEM;
    }

    @Override
    public void act(InteractiveEntity player) {
        if (command == null) { // Loaded from a save.
            command = Command.RELAX;
        }
        if (throwCooldown > 0) {
            throwCooldown--;
        }
        switch (command) {
            case RELAX -> {
                if (isNear(player, GameSettings.GOLEM_SIGHT_RANGE)) {
                    command = Command.TRACK;
                } else {
                    wander();
                }
            }
            case TRACK -> track(player);
            case WINDUP -> slam();
            case THROW -> release(player);
        }
    }

    private void track(InteractiveEntity player) {
        boolean close = isNear(player, GameSettings.GOLEM_ATTACK_RANGE);
        if (!isNear(player, GameSettings.GOLEM_SIGHT_RANGE)) {
            command = Command.RELAX;
        } else if (!stateManager.canAct()) {
            stand();
        } else if (close && canAttack()) {
            stand();
            face(player);
            stateManager.perform(
                    stateManager.facing(WINDUP), GameSettings.GOLEM_WINDUP_TICKS);
            makeSound(Sound.GOLEM_WINDUP);
            command = Command.WINDUP;
        } else if (!close && throwCooldown == 0) {
            stand();
            face(player);
            stateManager.perform(stateManager.facing(THROW));
            makeSound(Sound.GOLEM_THROW);
            command = Command.THROW;
        } else if (close) {
            stand();
            face(player);
        } else {
            pursue(player);
        }
    }

    /** Slams the ground once its fists are up. */
    private void slam() {
        if (stateManager.isBusy()) {
            return;
        }
        stateManager.perform(stateManager.facing(SLAM));
        makeSound(Sound.GOLEM_SLAM);
        strike();
        startCooldown();
        command = Command.TRACK;
    }

    /** Lets go of the rock once its arm is thrown forward. */
    private void release(InteractiveEntity player) {
        if (stateManager.isBusy()) {
            return;
        }
        if (player.isCollidable()) {
            shoot(BulletType.ROCK, player, 0.75);
        }
        throwCooldown = GameSettings.GOLEM_THROW_COOLDOWN;
        command = Command.TRACK;
    }

    @Override
    protected double getHeaviness() {
        return GameSettings.GOLEM_HEAVINESS;
    }

    @Override
    protected Sound getStepSound() {
        return Sound.GOLEM_STEP;
    }

    @Override
    protected int getAttackCooldown() {
        return GameSettings.GOLEM_ATTACK_COOLDOWN;
    }

    @Override
    protected Attack getAttack() {
        return new SplashAttack(stats.getAttack(), GameSettings.GOLEM_SLAM_REACH,
                GameSettings.GOLEM_SLAM_RADIUS, GameSettings.GOLEM_SLAM_KNOCKBACK);
    }

    @Override
    public int getWidth() {
        return GameSettings.GOLEM_WIDTH;
    }

    @Override
    public int getHeight() {
        return GameSettings.GOLEM_HEIGHT;
    }

    @Override
    public void loadTexture() {
        stateManager.loadTexture("textures/mobs/golem", getWidth(), getHeight());
    }

    @Override
    public int getDefense() {
        return GameSettings.GOLEM_DEFENSE;
    }

    @Override
    public int getMagicResist() {
        return GameSettings.GOLEM_MAGIC_RESIST;
    }
}
