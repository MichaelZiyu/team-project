package game.interactor.gameModel.entityStates;

/**
 * Manages horizontal movement requests.
 *
 * Leftward movement is negative, while rightward movement is positive.
 */
public class HorizontalMovementState extends MovementState {

    private static final long serialVersionUID = 1L;

    public void startMovingLeft() {
        startNegative();
    }

    public void stopMovingLeft() {
        stopNegative();
    }

    public void startMovingRight() {
        startPositive();
    }

    public void stopMovingRight() {
        stopPositive();
    }
}