package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.systems.systemBoundaries.Collidable;

import java.util.List;
import java.awt.geom.Rectangle2D;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Keeps an entity aiming at one enemy, for as long as that is in range. */
public final class TargetLock {

    private final Collidable user;
    private final Supplier<? extends List<? extends Collidable>> enemies;
    private final Predicate<Collidable> preferred;
    private Collidable target;
    /** Whether its user picked the target by hand, which it then keeps. */
    private boolean pickedByHand;

    /**
     * Creates a lock on nobody yet, which takes any enemy alike.
     *
     * @param user who aims
     * @param enemies returns the enemies in range, the nearest first
     */
    public TargetLock(Collidable user, Supplier<? extends List<? extends Collidable>> enemies) {
        this(user, enemies, enemy -> true);
    }

    /**
     * Creates a lock on nobody yet, which goes for some enemies before any other.
     *
     * @param user who aims
     * @param enemies returns the enemies in range, the nearest first
     * @param preferred tells the enemies to lock onto first, whenever there are any in range
     */
    public TargetLock(Collidable user, Supplier<? extends List<? extends Collidable>> enemies,
            Predicate<Collidable> preferred) {
        this.user = user;
        this.enemies = enemies;
        this.preferred = preferred;
    }

    /**
     * Locks onto the nearest preferred enemy, first of all ahead, or else the nearest other,
     * unless it is locked onto one already. A preferred enemy coming in range takes the place of
     * another that was not picked by hand.
     *
     * @param facing the way the user faces
     * @param wanted the direction from the current target to a neighboring enemy; or null
     */
    void update(Direction facing, Direction wanted) {
        List<? extends Collidable> inRange = enemies.get();
        List<? extends Collidable> first = inRange.stream().filter(preferred).toList();
        if (target == null || !inRange.contains(target)) {
            target = null;
            pickedByHand = false;
            lockOntoNearest(facing, first.isEmpty() ? inRange : first);
        } else if (wanted != null) {
            pickedByHand = switchToNeighbor(wanted, inRange) || pickedByHand;
        } else if (!pickedByHand && !first.isEmpty() && !preferred.test(target)) {
            lockOntoNearest(facing, first);
        }
    }

    private void lockOntoNearest(Direction facing, List<? extends Collidable> candidates) {
        target = candidates.stream().filter(enemy -> directionOf(enemy) == facing)
                .findFirst().orElse(null);
        if (target == null && !candidates.isEmpty()) {
            target = candidates.getFirst();
        }
    }

    /**
     * Picks the nearest enemy on the requested side of the current target's visible center.
     *
     * @return whether there were any
     */
    private boolean switchToNeighbor(Direction direction, List<? extends Collidable> inRange) {
        Rectangle2D origin = target.getSeenBox();
        Collidable next = null;
        double nearestDistance = Double.POSITIVE_INFINITY;
        for (Collidable enemy : inRange) {
            if (enemy == target) {
                continue;
            }
            Rectangle2D box = enemy.getSeenBox();
            double dx = box.getCenterX() - origin.getCenterX();
            double dy = box.getCenterY() - origin.getCenterY();
            if (dx * direction.x() + dy * direction.y() <= 0) {
                continue;
            }
            double distance = dx * dx + dy * dy;
            if (distance < nearestDistance) {
                next = enemy;
                nearestDistance = distance;
            }
        }
        if (next == null) {
            return false;
        }
        target = next;
        return true;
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
