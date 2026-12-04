package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.systems.inventorysystem.InventorySystem;
import game.interactor.interactions.Attack;
import game.interactor.interactions.Interaction;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.systemBoundaries.Team;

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
            strike();
            startCooldown();
        }
    }

    /** Does what the mob's attack does, without showing it. */
    protected final void strike() {
        InteractiveSystem.broadcast(
                new Interaction(this, stateManager.getFacing(), getAttack()));
    }

    /** Makes the mob wait before it may attack again. */
    protected final void startCooldown() {
        cooldown = getAttackCooldown();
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
        walk(distanceRight(target), distanceUp(target));
    }

    /** Walks towards an entity, jumping onto a terrace in the way. */
    protected void pursue(InteractiveEntity target) {
        walkTowards(target);
        if (isBlockedByTerrace()) {
            jump();
        }
    }

    /**
     * Starts walking across the way to an entity, in the one of the eight ways nearest to that.
     *
     * @param side 1 to go one way around it, -1 to go the other
     */
    protected void walkAround(InteractiveEntity target, int side) {
        double right = -distanceUp(target) * side;
        double up = distanceRight(target) * side;
        // Less than half of a diagonal's angle away from straight is straight.
        double least = Math.max(Math.abs(right), Math.abs(up)) * Math.tan(Math.PI / 8);
        walk(Math.abs(right) < least ? 0 : right, Math.abs(up) < least ? 0 : up);
    }

    /** Starts walking to a place this far to the right and this far up. */
    private void walk(double right, double up) {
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
