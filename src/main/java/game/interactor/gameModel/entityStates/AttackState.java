package game.interactor.gameModel.entityStates;

/** Attacking, or doing anything else that takes a number of ticks. */
final class AttackState implements EntityState {

    private final String animation;
    private final EntityState next;
    private int remainingTicks;

    /**
     * Creates an attack.
     *
     * @param animation the animation that shows it, whatever is requested meanwhile
     * @param durationTicks how many ticks it lasts
     * @param next the state after it
     */
    AttackState(String animation, int durationTicks, EntityState next) {
        this.animation = animation;
        this.remainingTicks = durationTicks;
        this.next = next;
    }

    @Override
    public String getAnimation() {
        return animation;
    }

    /** Returns how many more ticks it lasts. */
    int getRemainingTicks() {
        return remainingTicks;
    }

    @Override
    public boolean isBusy() {
        return true;
    }

    @Override
    public EntityState tick() {
        if (remainingTicks == 0) {
            return next;
        }
        remainingTicks--;
        return this;
    }
}
