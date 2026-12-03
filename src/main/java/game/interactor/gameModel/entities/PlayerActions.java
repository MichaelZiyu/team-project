package game.interactor.gameModel.entities;

/**
 * Defines the actions that can be requested
 * from the local player.
 */
public interface PlayerActions {

    void startMovingForward();

    void stopMovingForward();

    void startMovingBackward();

    void stopMovingBackward();

    void startMovingLeft();

    void stopMovingLeft();

    void startMovingRight();

    void stopMovingRight();

    void startRunning();

    void stopRunning();

    void attack();
}
