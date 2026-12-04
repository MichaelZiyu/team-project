package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Sound;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.interactions.Attack;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.SweepAttack;
import game.settings.GameSettings;

/**
 * A mob that follows the player it sees, jumping onto terraces in its way, and attacks them from
 * close by.
 */
public class Zombie extends Mob {
    private static final long serialVersionUID = 1L;

    private enum Command {
        RELAX,
        TRACK,
        JUMP,
        ATTACK
    }

    private Command command = Command.RELAX;

    public Zombie(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.ZOMBIE_HP,
                GameSettings.ZOMBIE_ATTACK,
                GameSettings.ZOMBIE_RUN_COEFFICIENT,
                GameSettings.ZOMBIE_WALKING_SPEED
        ), id, textureLoader);
    }

    @Override
    public EntityType getType() {
        return EntityType.ZOMBIE;
    }

    /** Groans now and then, on each computer for itself. */
    @Override
    public void tick() {
        super.tick();
        if (Math.random() * GameSettings.ZOMBIE_GROAN_TICKS < 1) {
            InteractiveSystem.play(Sound.ZOMBIE, this);
        }
    }

    @Override
    public void act(InteractiveEntity player) {
        switch (command) {
            case RELAX -> relax(player);
            case TRACK -> track(player);
            case JUMP -> jump(player);
            case ATTACK -> attack(player);
        }
    }

    private void relax(InteractiveEntity player) {
        if (isNear(player, GameSettings.ZOMBIE_SIGHT_RANGE)) {
            command = Command.TRACK;
        } else {
            wander();
        }
    }

    private void track(InteractiveEntity player) {
        if (!isNear(player, GameSettings.ZOMBIE_SIGHT_RANGE)) {
            command = Command.RELAX;
        } else if (!isNear(player, GameSettings.ZOMBIE_ATTACK_RANGE)) {
            pursue(player);
            if (!isOnGround()) {
                command = Command.JUMP;
            }
        } else if (canAttack()) {
            command = Command.ATTACK;
        } else {
            stand();
        }
    }

    /** Keeps walking until it lands: stopping in the air would drop it back down. */
    private void jump(InteractiveEntity player) {
        walkTowards(player);
        if (isOnGround()) {
            command = Command.TRACK;
        }
    }

    private void attack(InteractiveEntity player) {
        walkTowards(player); // Only to face them: attacking stops it.
        attack();
        command = Command.TRACK;
    }

    @Override
    protected int getAttackCooldown() {
        return GameSettings.ZOMBIE_ATTACK_COOLDOWN;
    }

    @Override
    protected Attack getAttack() {
        return new SweepAttack(
                stats.getAttack(), GameSettings.ZOMBIE_ATTACK_RANGE, GameSettings.ZOMBIE_KNOCKBACK);
    }

    @Override
    public int getWidth() {
        return GameSettings.ZOMBIE_WIDTH;
    }

    @Override
    public int getHeight() {
        return GameSettings.ZOMBIE_HEIGHT;
    }

    @Override
    public void loadTexture() {
        stateManager.loadTexture("textures/mobs/zombie", getWidth(), getHeight());
    }
}
