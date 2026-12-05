package game.interactor.gameModel.entityStates;

import java.util.function.Supplier;

/**
 * Standing still or walking, as requested, in the entity's stance if it has one. The state other
 * states end in.
 */
final class FreeState implements EntityState {

    private final MovementRequests movement;
    private final Supplier<String> stance;

    FreeState(MovementRequests movement, Supplier<String> stance) {
        this.movement = movement;
        this.stance = stance;
    }

    @Override
    public String getAnimation() {
        String plain =
                movement.isResting() ? Animation.REST : Animation.moving(movement.getFacing());
        return Animation.inStance(plain, stance.get());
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
