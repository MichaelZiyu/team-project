package game.interactor.gameModel.entityStates;

/** Standing still to charge an item, aiming it with the movement requests, until released. */
final class ChargeState implements EntityState {

    private final MovementRequests movement;
    private final String item;
    private double aimX;
    private double aimY;

    ChargeState(MovementRequests movement, String item) {
        this.movement = movement;
        this.item = item;
        aim(movement.getFacing().x(), movement.getFacing().y());
        tick();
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
        return Animation.attacking(movement.getFacing(), item);
    }

    @Override
    public boolean isBusy() {
        return true;
    }

    @Override
    public EntityState tick() {
        if (!movement.isResting()) {
            aim(movement.getHorizontalDirection(), -movement.getVerticalDirection());
        }
        return this;
    }

    String getItem() {
        return item;
    }
}
