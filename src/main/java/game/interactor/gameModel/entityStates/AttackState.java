package game.interactor.gameModel.entityStates;

/** Attacking one way, for a number of ticks. */
final class AttackState implements EntityState {

    private final Direction direction;
    private final EntityState next;
    private int remainingTicks;

    /**
     * Creates an attack.
     *
     * @param direction the way it goes, whatever is requested meanwhile
     * @param durationTicks how many ticks it lasts
     * @param next the state after it
     */
    AttackState(Direction direction, int durationTicks, EntityState next) {
        this.direction = direction;
        this.remainingTicks = durationTicks;
        this.next = next;
    }

    @Override
    public Animation getAnimation() {
        return Animation.attacking(direction);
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
