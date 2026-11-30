package game.interactor.gameModel.entityStates;

import java.io.Serializable;

/**
 * Represents movement along a single axis.
 *
 * Opposing directions are tracked independently.
 * When both directions are active, the most recently
 * activated direction takes priority.
 */
public abstract class MovementState implements Serializable {

    private static final long serialVersionUID = 1L;

    private boolean negativeActive = false;
    private boolean positiveActive = false;

    /**
     * The most recently activated direction.
     * -1 represents negative movement and 1 represents positive movement.
     */
    private int lastDirection = 0;

    protected void startNegative() {
        if (!negativeActive) {
            negativeActive = true;
            lastDirection = -1;
        }
    }

    protected void stopNegative() {
        negativeActive = false;
    }

    protected void startPositive() {
        if (!positiveActive) {
            positiveActive = true;
            lastDirection = 1;
        }
    }

    protected void stopPositive() {
        positiveActive = false;
    }

    /**
     * Returns the effective movement direction.
     *
     * If both directions are active, the most recently activated
     * direction takes priority.
     *
     * @return -1, 0, or 1
     */
    public int getDirection() {
        if (negativeActive && positiveActive) {
            return lastDirection;
        }

        return (positiveActive ? 1 : 0)
                - (negativeActive ? 1 : 0);
    }

    /**
     * Returns whether this axis is currently stationary.
     */
    public boolean isResting() {
        return getDirection() == 0;
    }

    /**
     * Clears all active movement requests.
     */
    public void reset() {
        negativeActive = false;
        positiveActive = false;
        lastDirection = 0;
    }
}