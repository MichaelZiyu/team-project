package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.systems.systemBoundaries.Collidable;

/**
 * Standing still to charge an item, until released. It is aimed straight at an enemy, which the
 * movement requests choose, or with them alone if there is none. The item flashes once charged.
 */
final class ChargeState implements EntityState {

    /** How long the flash lasts. */
    private static final int FLASH_TICKS = 12;

    private final MovementRequests movement;
    private final TargetLock lock;
    private final String item;
    private final Runnable onCharged;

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
     * @param onCharged run once it is charged
     */
    ChargeState(MovementRequests movement, TargetLock lock, String item, int chargeTicks,
            Runnable onCharged) {
        this.movement = movement;
        this.lock = lock;
        this.item = item;
        this.remainingTicks = chargeTicks;
        this.onCharged = onCharged;
        aim(movement.getFacing().x(), movement.getFacing().y());
        movement.takeNewRequest(); // Made before charging.
        aim();
    }

    /** Aims at the enemy, turning to face it, or one of eight ways. */
    private void aim() {
        lock.update(movement.getFacing(), movement.takeNewRequest());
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

    @Override
    public boolean isBusy() {
        return true;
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

    boolean isCharged() {
        return remainingTicks <= 0;
    }

    String getItem() {
        return item;
    }
}
