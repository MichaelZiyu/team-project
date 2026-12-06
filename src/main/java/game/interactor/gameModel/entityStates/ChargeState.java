package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.systems.systemBoundaries.Collidable;

/**
 * Charging an item, until released, while walking slowly. It is aimed straight at the nearest
 * enemy, first of all ahead, for as long as that is in range; with the movement requests alone if
 * there is none. While running is asked for, such as with shift held, the entity stands, and the
 * movement requests choose among the enemies instead. The item flashes once charged, and then
 * may glow until let go of.
 */
final class ChargeState implements EntityState {

    /** How long the flash lasts. */
    private static final int FLASH_TICKS = 12;

    private final MovementRequests movement;
    private final TargetLock lock;
    private final String item;
    private final Runnable onCharged;
    private final double walkingShare;
    private final boolean hovers;

    /** How many ticks are left until it is charged; negative after that. */
    private int remainingTicks;

    private double aimX;
    private double aimY;

    /**
     * Starts charging.
     *
     * @param movement aims the item
     * @param lock finds an enemy to aim at
     * @param item the item's name
     * @param chargeTicks how many ticks it takes to charge
     * @param walkingShare how much of its usual speed the entity walks at meanwhile
     * @param hovers whether the entity hangs in the air meanwhile
     * @param onCharged run once it is charged
     */
    ChargeState(MovementRequests movement, TargetLock lock, String item, int chargeTicks,
            double walkingShare, boolean hovers, Runnable onCharged) {
        this.hovers = hovers;
        this.movement = movement;
        this.lock = lock;
        this.item = item;
        this.remainingTicks = chargeTicks;
        this.walkingShare = walkingShare;
        this.onCharged = onCharged;
        aim(movement.getFacing().x(), movement.getFacing().y());
        movement.takeNewRequest(); // Made before charging.
        aim();
    }

    /** Aims at the enemy, turning to face it, or one of eight ways. */
    private void aim() {
        Direction wanted = movement.takeNewRequest();
        lock.update(movement.getFacing(), movement.isRunning() ? wanted : null);
        if (lock.getTarget() != null) {
            double[] way = lock.getWay();
            aim(way[0], way[1]);
            movement.face(Direction.nearestTo(aimX, aimY));
        } else if (!movement.isResting()) {
            aim(movement.getHorizontalDirection(), -movement.getVerticalDirection());
        }
    }

    private void aim(double x, double y) {
        double length = Math.hypot(x, y);
        if (length > 0) { // Not right on top of the enemy.
            aimX = x / length;
            aimY = y / length;
        }
    }

    /** Returns the enemy it is aimed at, or null if there is none. */
    Collidable getTarget() {
        return lock.getTarget();
    }

    /** Returns the way it aims, across and up the world: a length of 1 in all. */
    double[] getAim() {
        return new double[]{aimX, aimY};
    }

    @Override
    public String getAnimation() {
        boolean flashing = isCharged() && remainingTicks > -FLASH_TICKS;
        return flashing
                ? Animation.charged(movement.getFacing(), item)
                : Animation.attacking(movement.getFacing(), item);
    }

    /** Names the animation of the item glowing, once charged and done flashing; null before. */
    String getGlowingAnimation() {
        return isCharged() && remainingTicks <= -FLASH_TICKS
                ? Animation.glowing(movement.getFacing(), item) : null;
    }

    @Override
    public boolean isBusy() {
        return true;
    }

    /** It does not walk while running is asked for: the movement requests choose an enemy. */
    @Override
    public double getWalkingShare() {
        return movement.isRunning() ? 0 : walkingShare;
    }

    @Override
    public EntityState tick() {
        remainingTicks--;
        if (remainingTicks == 0) {
            onCharged.run();
        }
        aim();
        return this;
    }

    /** Returns whether the entity hangs in the air while it charges. */
    boolean hovers() {
        return hovers;
    }

    boolean isCharged() {
        return remainingTicks <= 0;
    }

    /** Returns how many more ticks it takes to charge: 0 or less once it is charged. */
    int getRemainingTicks() {
        return remainingTicks;
    }

    String getItem() {
        return item;
    }
}
