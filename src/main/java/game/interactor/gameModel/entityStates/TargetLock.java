package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.systems.systemBoundaries.Collidable;

import java.util.List;
import java.util.function.Supplier;

/** Keeps an entity aiming at one enemy, for as long as that is in range. */
public final class TargetLock {

    private final Collidable user;
    private final Supplier<? extends List<? extends Collidable>> enemies;
    private Collidable target;

    /**
     * Creates a lock on nobody yet.
     *
     * @param user who aims
     * @param enemies returns the enemies in range, the nearest first
     */
    public TargetLock(Collidable user, Supplier<? extends List<? extends Collidable>> enemies) {
        this.user = user;
        this.enemies = enemies;
    }

    /**
     * Locks onto the nearest enemy, first of all ahead, unless it is locked onto one already.
     *
     * @param facing the way the user faces
     * @param wanted the way to look for another enemy, taking turns if there are several; or null
     */
    void update(Direction facing, Direction wanted) {
        List<? extends Collidable> inRange = enemies.get();
        if (!inRange.contains(target)) {
            target = null;
            lookFor(facing, inRange);
            if (target == null && !inRange.isEmpty()) {
                target = inRange.getFirst();
            }
        } else if (wanted != null) {
            lookFor(wanted, inRange);
        }
    }

    private void lookFor(Direction direction, List<? extends Collidable> inRange) {
        List<? extends Collidable> there = inRange.stream()
                .filter(enemy -> directionOf(enemy) == direction)
                .toList();
        if (!there.isEmpty()) {
            target = there.get((there.indexOf(target) + 1) % there.size());
        }
    }

    private Direction directionOf(Collidable enemy) {
        double[] way = user.directionTo(enemy);
        return Direction.nearestTo(way[0], way[1]);
    }

    /** Returns the way to the enemy, for a length of 1. */
    double[] getWay() {
        return user.directionTo(target);
    }

    /** Returns the enemy it is locked onto, or null if there is none in range. */
    Collidable getTarget() {
        return target;
    }
}
