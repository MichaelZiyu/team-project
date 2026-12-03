package game.interactor.gameModel.entityStates;

/** Standing still or walking, as requested. The state other states end in. */
final class FreeState implements EntityState {

    private final MovementRequests movement;

    FreeState(MovementRequests movement) {
        this.movement = movement;
    }

    @Override
    public Animation getAnimation() {
        return movement.isResting() ? Animation.REST : Animation.moving(movement.getFacing());
    }

    @Override
    public boolean isBusy() {
        return false;
    }

    @Override
    public EntityState tick() {
        return this;
    }
}
