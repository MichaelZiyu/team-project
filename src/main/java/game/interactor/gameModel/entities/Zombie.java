package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.systems.Attack;
import game.interactor.gameModel.systems.InteractiveEntity;
import game.interactor.gameModel.systems.SweepAttack;
import game.settings.GameSettings;

/** A mob that follows the player it sees, and attacks them from close by. */
public class Zombie extends Mob {
    private static final long serialVersionUID = 1L;

    private enum Command {
        RELAX,
        TRACK,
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

    @Override
    public void act(InteractiveEntity player) {
        switch (command) {
            case RELAX -> relax(player);
            case TRACK -> track(player);
            case ATTACK -> attack(player);
        }
    }

    private void relax(InteractiveEntity player) {
        stand();
        if (isNear(player, GameSettings.ZOMBIE_SIGHT_RANGE)) {
            command = Command.TRACK;
        }
    }

    private void track(InteractiveEntity player) {
        if (!isNear(player, GameSettings.ZOMBIE_SIGHT_RANGE)) {
            command = Command.RELAX;
        } else if (!isNear(player, GameSettings.ZOMBIE_ATTACK_RANGE)) {
            walkTowards(player);
        } else if (canAttack()) {
            command = Command.ATTACK;
        } else {
            stand();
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
    public Attack getAttack() {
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
