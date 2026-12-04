package game.interactor.gameModel.entityStates;

/**
 * Standing still to charge an item, aiming it with the movement requests, until released. The item
 * flashes once it is charged.
 */
final class ChargeState implements EntityState {

    /** How long the flash lasts. */
    private static final int FLASH_TICKS = 12;

    private final MovementRequests movement;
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
     * @param item the item's name
     * @param chargeTicks how many ticks it takes to charge
     * @param onCharged run once it is charged
     */
    ChargeState(MovementRequests movement, String item, int chargeTicks, Runnable onCharged) {
        this.movement = movement;
        this.item = item;
        this.remainingTicks = chargeTicks;
        this.onCharged = onCharged;
        aim(movement.getFacing().x(), movement.getFacing().y());
        followRequests();
    }

    private void followRequests() {
        if (!movement.isResting()) {
            aim(movement.getHorizontalDirection(), -movement.getVerticalDirection());
        }
    }

    /** Aims one of eight ways. */
    private void aim(int x, int y) {
        double length = Math.hypot(x, y);
        aimX = x / length;
        aimY = y / length;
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
        followRequests();
        return this;
    }

    boolean isCharged() {
        return remainingTicks <= 0;
    }

    String getItem() {
        return item;
    }
}
