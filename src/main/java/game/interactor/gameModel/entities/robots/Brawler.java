package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.Attack;
import game.interactor.interactions.SweepAttack;

/**
 * A mob that follows the player it sees, jumping onto terraces in its way, and attacks them from
 * close by, such as a zombie. Each kind says how far it sees and reaches.
 */
public abstract class Brawler extends Mob {
    private static final long serialVersionUID = 1L;

    private enum Command {
        RELAX,
        TRACK,
        JUMP,
        ATTACK
    }

    private Command command = Command.RELAX;

    protected Brawler(EntityStats stats, String id, LoadTextureBoundary textureLoader) {
        super(stats, id, textureLoader);
    }

    /** Returns how far away it notices a player, in pixels. */
    protected abstract int getSightRange();

    /** Returns how far its attack reaches, in pixels. */
    protected abstract int getReach();

    /** Returns how far its attack knocks its targets back, in pixels. */
    protected abstract double getKnockback();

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
        if (isNear(player, getSightRange())) {
            command = Command.TRACK;
        } else {
            wander();
        }
    }

    private void track(InteractiveEntity player) {
        if (!isNear(player, getSightRange())) {
            command = Command.RELAX;
        } else if (!isNear(player, getReach())) {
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
    protected Attack getAttack() {
        return new SweepAttack(stats.getAttack(), getReach(), getKnockback());
    }
}
