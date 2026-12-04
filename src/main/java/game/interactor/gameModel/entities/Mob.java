package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.inventorysystem.InventorySystem;
import game.interactor.gameModel.systems.Attack;
import game.interactor.gameModel.systems.Interaction;
import game.interactor.gameModel.systems.InteractiveEntity;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.Robot;
import game.interactor.gameModel.systems.Team;

/**
 * A monster. Each kind decides what to do in {@link #act}, out of the
 * abilities all mobs have here.
 */
public abstract class Mob extends Entity implements Robot {
    private static final long serialVersionUID = 1L;

    /** How many ticks are left until the mob may attack again. */
    private int cooldown;

    protected Mob(EntityStats stats, String id, LoadTextureBoundary textureLoader) {
        super(stats, id, textureLoader);
    }

    /** Returns how many ticks the mob waits between attacks. */
    protected abstract int getAttackCooldown();

    /** Returns how the mob attacks. */
    protected abstract Attack getAttack();

    @Override
    public Team getTeam() {
        return Team.MOBS;
    }

    @Override
    public void tick() {
        super.tick();
        if (cooldown > 0) {
            cooldown--;
        }
    }

    protected boolean canAttack() {
        return cooldown == 0;
    }

    /** Attacks the way the mob faces, if it can act. */
    protected void attack() {
        if (startAttack(InventorySystem.EMPTY_HANDS)) {
            InteractiveSystem.broadcast(
                    new Interaction(this, stateManager.getFacing(), getAttack()));
            cooldown = getAttackCooldown();
        }
    }

    /** Returns whether an entity is within a distance, in pixels, and not out of reach. */
    protected boolean isNear(InteractiveEntity other, double distance) {
        return other.isCollidable()
                && Math.hypot(distanceRight(other), distanceUp(other)) <= distance;
    }

    /** Stops walking. */
    protected void stand() {
        stateManager.resetMovement();
    }

    /** Starts walking towards an entity, facing it. */
    protected void walkTowards(InteractiveEntity target) {
        double right = distanceRight(target);
        double up = distanceUp(target);
        stand();
        // The mob faces the way it was told last, so that is the longer way.
        if (Math.abs(right) > Math.abs(up)) {
            walkUpOrDown(up);
            walkLeftOrRight(right);
        } else {
            walkLeftOrRight(right);
            walkUpOrDown(up);
        }
    }

    /** Walks left or right, unless that is less than a step. */
    private void walkLeftOrRight(double right) {
        if (right > stats.getWalkingSpeed()) {
            stateManager.startMovingRight();
        } else if (right < -stats.getWalkingSpeed()) {
            stateManager.startMovingLeft();
        }
    }

    /** Walks up or down, unless that is less than a step. */
    private void walkUpOrDown(double up) {
        if (up > stats.getWalkingSpeed()) {
            stateManager.startMovingForward();
        } else if (up < -stats.getWalkingSpeed()) {
            stateManager.startMovingBackward();
        }
    }

    private double distanceRight(InteractiveEntity other) {
        return other.getLocation()[0] - getLocation()[0];
    }

    private double distanceUp(InteractiveEntity other) {
        return other.getLocation()[1] - getLocation()[1];
    }
}
