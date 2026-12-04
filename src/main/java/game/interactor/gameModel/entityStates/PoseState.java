package game.interactor.gameModel.entityStates;

import java.util.function.Supplier;

/** Holding a pose, such as a raised shield, until another state is entered. */
final class PoseState implements EntityState {

    private final Supplier<String> animation;
    private final boolean busy;

    /**
     * Creates a pose.
     *
     * @param animation returns the animation to show, asked each tick
     * @param busy whether the pose has to end before the entity does anything else
     */
    PoseState(Supplier<String> animation, boolean busy) {
        this.animation = animation;
        this.busy = busy;
    }

    @Override
    public String getAnimation() {
        return animation.get();
    }

    @Override
    public boolean isBusy() {
        return busy;
    }

    @Override
    public EntityState tick() {
        return this;
    }
}
