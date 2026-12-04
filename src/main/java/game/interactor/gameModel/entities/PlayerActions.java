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

    /** Uses the item in hand, such as attacking with a weapon. */
    void attack();

    /** Lets go of the item in hand, such as releasing a charged staff. */
    void stopAttacking();

    /** Changes the item in hand, such as a charged staff to keep its charge. */
    void transformItem();

    void raiseShield();

    void lowerShield();

    /** Takes the item in a hotbar slot in hand. */
    void selectSlot(int slot);
}
