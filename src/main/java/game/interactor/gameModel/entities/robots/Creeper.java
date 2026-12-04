package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Sound;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entityStates.StatusState;
import game.interactor.interactions.Attack;
import game.interactor.interactions.ExplosionAttack;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.settings.GameSettings;

/**
 * A mob that looks almost like a player. It follows the player it sees; once close, it strolls
 * around them as if it meant no harm, then runs at them and blows itself up.
 */
public class Creeper extends Mob {
    private static final long serialVersionUID = 1L;

    private static final String IGNITING = "ignite";
    private static final String EXPLOSION = "explode";

    private enum Command {
        RELAX,
        TRACK,
        STROLL,
        DASH,
        EXPLODE
    }

    private Command command = Command.RELAX;

    /** How many ticks it has followed its command for. */
    private int commandTicks;

    /** Which way around the player it strolls: 1 or -1. */
    private int strollSide = 1;

    public Creeper(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.CREEPER_HP,
                GameSettings.CREEPER_DAMAGE,
                GameSettings.CREEPER_RUN_COEFFICIENT,
                GameSettings.CREEPER_WALKING_SPEED
        ), id, textureLoader);
    }

    @Override
    public EntityType getType() {
        return EntityType.CREEPER;
    }

    @Override
    public void act(InteractiveEntity player) {
        commandTicks++;
        switch (command) {
            case RELAX -> relax(player);
            case TRACK -> track(player);
            case STROLL -> stroll(player);
            case DASH -> dash(player);
            case EXPLODE -> explode();
        }
    }

    private void start(Command next) {
        command = next;
        commandTicks = 0;
    }

    private void relax(InteractiveEntity player) {
        if (isNear(player, GameSettings.CREEPER_SIGHT_RANGE)) {
            start(Command.TRACK);
        } else {
            wander();
        }
    }

    private void track(InteractiveEntity player) {
        if (!isNear(player, GameSettings.CREEPER_SIGHT_RANGE)) {
            start(Command.RELAX);
        } else if (canAttack() && isNear(player, GameSettings.CREEPER_STROLL_RANGE)) {
            start(Command.STROLL);
        } else if (isNear(player, GameSettings.CREEPER_FOLLOW_DISTANCE)) {
            stand();
        } else {
            pursue(player);
        }
    }

    /** Walks across the way to the player, now and then turning around, then lights its fuse. */
    private void stroll(InteractiveEntity player) {
        // Further than where it starts, as strolling takes it a little further away.
        if (!isNear(player, GameSettings.CREEPER_SIGHT_RANGE)) {
            startCooldown();
            start(Command.TRACK);
        } else if (commandTicks > GameSettings.CREEPER_STROLL_TICKS
                && stateManager.startPose(IGNITING)) {
            makeSound(Sound.CREEPER_IGNITE);
            start(Command.DASH);
        } else {
            if (commandTicks % GameSettings.CREEPER_TURN_TICKS == 1) {
                strollSide = Math.random() < 0.5 ? 1 : -1;
            }
            walkAround(player, strollSide);
        }
    }

    private void dash(InteractiveEntity player) {
        pursue(player);
        stateManager.startRunning();
        if (commandTicks >= GameSettings.CREEPER_FUSE_TICKS) {
            stateManager.perform(EXPLOSION);
            makeSound(Sound.CREEPER_EXPLODE);
            strike();
            start(Command.EXPLODE);
        }
    }

    /** Dies once the explosion has been seen. */
    private void explode() {
        if (!stateManager.isBusy()) {
            stats.setHp(0);
        }
    }

    /** Does nothing to a creeper that has already blown up. */
    @Override
    public void addStatus(StatusState status) {
        if (!stateManager.getAnimationName().equals(EXPLOSION)) {
            super.addStatus(status);
        }
    }

    @Override
    protected int getAttackCooldown() {
        return GameSettings.CREEPER_COOLDOWN;
    }

    @Override
    protected Attack getAttack() {
        return new ExplosionAttack(
                stats.getAttack(), GameSettings.CREEPER_DAMAGE_DECAY,
                GameSettings.CREEPER_KNOCKBACK, GameSettings.CREEPER_KNOCKBACK_DECAY,
                GameSettings.CREEPER_DECAY_DISTANCE);
    }

    @Override
    public int getWidth() {
        return GameSettings.PLAYER_WIDTH;
    }

    @Override
    public int getHeight() {
        return GameSettings.PLAYER_HEIGHT;
    }

    @Override
    public void loadTexture() {
        stateManager.loadTexture("textures/mobs/creeper", getWidth(), getHeight());
    }
}
