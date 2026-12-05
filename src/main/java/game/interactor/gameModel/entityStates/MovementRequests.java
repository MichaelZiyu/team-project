package game.interactor.gameModel.entityStates;

/**
 * Where an entity has been asked to go, such as by the keys held down,
 * and which way that leaves it facing.
 *
 * Requests are remembered in every state, so an entity that stops to
 * attack walks on afterwards if its keys are still held.
 */
final class MovementRequests {

    private MovementAxis horizontal = new MovementAxis();
    private MovementAxis vertical = new MovementAxis();

    /** Whether the horizontal axis was requested most recently: it then decides the facing. */
    private boolean horizontalPriority;

    private boolean running;

    /** The way the entity runs whatever is requested, as {@link StatusState#drive} says; null for none. */
    private int[] driven;

    private Direction facing = Direction.DOWN;

    /** The last direction requested anew, as by a key pressed; null once taken. */
    private Direction newRequest;

    void start(Direction direction) {
        if (axisOf(direction).start(direction.sign())) {
            newRequest = direction;
        }
        horizontalPriority = direction.isHorizontal();
        turn();
    }

    void stop(Direction direction) {
        axisOf(direction).stop(direction.sign());
        turn();
    }

    void setRunning(boolean running) {
        this.running = running;
    }

    /** Withdraws every request. The entity keeps facing the same way. */
    void reset() {
        horizontal = new MovementAxis();
        vertical = new MovementAxis();
        horizontalPriority = false;
        running = false;
    }

    private MovementAxis axisOf(Direction direction) {
        return direction.isHorizontal() ? horizontal : vertical;
    }

    /** Returns the direction requested anew since this was last asked, or null if there is none. */
    Direction takeNewRequest() {
        Direction taken = newRequest;
        newRequest = null;
        return taken;
    }

    /**
     * Makes the entity run one way, whatever is requested, and face it; requests are still
     * remembered for when it is free again.
     *
     * @param way how much across, 1 for right, and up or down, -1 for up; null to free it
     */
    void drive(int[] way) {
        if (way == null && driven == null) {
            return; // Left facing whichever way it was made to.
        }
        driven = way;
        turn();
    }

    /** Faces a direction, whatever is requested, until the next {@link #turn}. */
    void face(Direction direction) {
        facing = direction;
    }

    /** Faces the way the entity now goes. Standing still keeps the last facing. */
    void turn() {
        int across = getHorizontalDirection();
        int upDown = getVerticalDirection();
        if (across != 0 && (horizontalPriority || upDown == 0)) {
            facing = across < 0 ? Direction.LEFT : Direction.RIGHT;
        } else if (upDown != 0) {
            facing = upDown < 0 ? Direction.UP : Direction.DOWN;
        }
    }

    int getHorizontalDirection() {
        return driven != null ? driven[0] : horizontal.getDirection();
    }

    int getVerticalDirection() {
        return driven != null ? driven[1] : vertical.getDirection();
    }

    boolean isResting() {
        return getHorizontalDirection() == 0 && getVerticalDirection() == 0;
    }

    boolean isRunning() {
        return running || driven != null;
    }

    /** Returns the way the entity goes, or went last. */
    Direction getFacing() {
        return facing;
    }
}
