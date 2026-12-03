package game.interactor.gameModel.entityStates;

/** Per-entity movement requests shared across behavior transitions. */
public final class MovementContext {
    final HorizontalMovementState horizontalState;
    final VerticalMovementState verticalState;
    boolean horizontalPriority;
    boolean running;

    public MovementContext() {
        this(new HorizontalMovementState(), new VerticalMovementState(), false, false);
    }

    MovementContext(HorizontalMovementState horizontalState, VerticalMovementState verticalState,
                    boolean horizontalPriority, boolean running) {
        this.horizontalState = horizontalState;
        this.verticalState = verticalState;
        this.horizontalPriority = horizontalPriority;
        this.running = running;
    }

    /** Called only when the active behavior accepts the request. */
    public void apply(MovementCommand command) {
        switch (command) {
            case START_FORWARD -> {
                verticalState.startMovingForward();
                horizontalPriority = false;
            }
            case STOP_FORWARD -> verticalState.stopMovingForward();
            case START_BACKWARD -> {
                verticalState.startMovingBackward();
                horizontalPriority = false;
            }
            case STOP_BACKWARD -> verticalState.stopMovingBackward();
            case START_LEFT -> {
                horizontalState.startMovingLeft();
                horizontalPriority = true;
            }
            case STOP_LEFT -> horizontalState.stopMovingLeft();
            case START_RIGHT -> {
                horizontalState.startMovingRight();
                horizontalPriority = true;
            }
            case STOP_RIGHT -> horizontalState.stopMovingRight();
            case START_RUNNING -> running = true;
            case STOP_RUNNING -> running = false;
            case RESET -> {
                horizontalState.reset();
                verticalState.reset();
                horizontalPriority = false;
                running = false;
            }
        }
    }

    public int getHorizontalDirection() {
        return horizontalState.getDirection();
    }

    public int getVerticalDirection() {
        return verticalState.getDirection();
    }

    public boolean isRunning() {
        return running;
    }

    public EntityStateMachine.Animation getAnimation() {
        int horizontal = getHorizontalDirection();
        int vertical = getVerticalDirection();
        if (horizontal != 0 && (horizontalPriority || vertical == 0)) {
            return horizontal < 0 ? EntityStateMachine.Animation.LEFT : EntityStateMachine.Animation.RIGHT;
        }
        if (vertical != 0) {
            return vertical < 0 ? EntityStateMachine.Animation.FORWARD : EntityStateMachine.Animation.BACKWARD;
        }
        return EntityStateMachine.Animation.REST;
    }
}
