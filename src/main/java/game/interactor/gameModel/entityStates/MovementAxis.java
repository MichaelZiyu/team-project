package game.interactor.gameModel.entityStates;

/**
 * Movement requests along a single axis.
 *
 * Opposing directions are tracked independently. When both are
 * requested, the most recent one takes priority.
 */
final class MovementAxis {

    private boolean negativeActive;
    private boolean positiveActive;

    /** The most recently requested direction: -1 or 1. */
    private int lastDirection;

    /**
     * Requests movement towards a sign, -1 or 1.
     *
     * @return whether it was not requested already
     */
    boolean start(int sign) {
        boolean alreadyActive = sign < 0 ? negativeActive : positiveActive;
        if (!alreadyActive) {
            setActive(sign, true);
            lastDirection = sign;
        }
        return !alreadyActive;
    }

    /** Withdraws the request for movement towards a sign, -1 or 1. */
    void stop(int sign) {
        setActive(sign, false);
    }

    private void setActive(int sign, boolean active) {
        if (sign < 0) {
            negativeActive = active;
        } else {
            positiveActive = active;
        }
    }

    /** Returns the effective direction: -1, 0 or 1. */
    int getDirection() {
        if (negativeActive && positiveActive) {
            return lastDirection;
        }
        return (positiveActive ? 1 : 0) - (negativeActive ? 1 : 0);
    }
}
