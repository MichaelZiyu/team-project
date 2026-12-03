package game.interactor.gameModel.entityStates;

/** A stationary attack lasting fifteen simulation ticks, matching the test attack animation. */
public final class AttackState implements MotionBehavior {
    private static final long serialVersionUID = 1L;
    public static final int DURATION_TICKS = 15;

    private int remainingTicks = DURATION_TICKS;

    @Override
    public MotionBehavior handle(MovementCommand command, MovementContext movement) {
        // Remember held and released keys for when the attack ends, without moving during it.
        movement.apply(command);
        return this;
    }

    @Override
    public MotionBehavior tick(MovementContext movement) {
        remainingTicks--;
        return remainingTicks == 0 ? MotionState.fromMovement(movement) : this;
    }

    @Override
    public EntityStateMachine.Animation getAnimation(MovementContext movement) {
        return EntityStateMachine.Animation.ATTACK;
    }
}
