package game.interactor.gameModel.entityStates;

/** Locomotion behaviors share the same WASD policy and retain requests across transitions. */
public enum MotionState implements LocomotionBehavior {
    REST,
    WALKING,
    RUNNING;

    @Override
    public MotionBehavior attack(MovementContext movement) {
        return new AttackState();
    }

    @Override
    public MotionBehavior handle(MovementCommand command, MovementContext movement) {
        movement.apply(command);
        return fromMovement(movement);
    }

    static MotionState fromMovement(MovementContext movement) {
        if (movement.getHorizontalDirection() == 0 && movement.getVerticalDirection() == 0) {
            return REST;
        }
        return movement.isRunning() ? RUNNING : WALKING;
    }

    @Override
    public int getHorizontalDirection(MovementContext movement) {
        return this == REST ? 0 : movement.getHorizontalDirection();
    }

    @Override
    public int getVerticalDirection(MovementContext movement) {
        return this == REST ? 0 : movement.getVerticalDirection();
    }

    /** Preserves the running request even while resting. */
    @Override
    public boolean isRunning(MovementContext movement) {
        return movement.isRunning();
    }

    @Override
    public boolean isResting() {
        return this == REST;
    }

    @Override
    public EntityStateMachine.Animation getAnimation(MovementContext movement) {
        return this == REST ? EntityStateMachine.Animation.REST : movement.getAnimation();
    }
}
