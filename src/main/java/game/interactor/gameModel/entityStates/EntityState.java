package game.interactor.gameModel.entityStates;

/**
 * What an entity is doing. Exactly one state is active at a time.
 *
 * To add another action, implement this interface and give
 * {@link EntityStateMachine} a method that enters it.
 */
interface EntityState {

    /** Returns the name of the animation to show in this state. */
    String getAnimation();

    /**
     * Returns whether the entity is taken up by this state: until it
     * ends, the entity can neither walk nor start another action.
     */
    boolean isBusy();

    /**
     * Returns how much of its usual speed the entity walks at in this state: none while it is
     * busy, unless the state says otherwise.
     */
    default double getWalkingShare() {
        return isBusy() ? 0 : 1;
    }

    /**
     * Advances this state by one tick.
     *
     * @return the state to be in from now on: this one, or the next
     */
    EntityState tick();
}
