package game.interactor.gameModel.entityStates;

/**
 * Manages vertical movement requests.
 *
 * Forward movement is negative, while backward movement is positive.
 */
public class VerticalMovementState extends MovementState {

    private static final long serialVersionUID = 1L;

    public void startMovingForward() {
        startNegative();
    }

    public void stopMovingForward() {
        stopNegative();
    }

    public void startMovingBackward() {
        startPositive();
    }

    public void stopMovingBackward() {
        stopPositive();
    }
}