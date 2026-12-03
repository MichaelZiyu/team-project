package game.interactor.gameModel.entityStates;

/** A behavior that supplies movement directions and a running flag. */
public interface LocomotionBehavior extends MotionBehavior {
    int getHorizontalDirection(MovementContext movement);

    int getVerticalDirection(MovementContext movement);

    boolean isRunning(MovementContext movement);
}
