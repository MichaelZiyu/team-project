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

    private Direction facing = Direction.DOWN;

    void start(Direction direction) {
        axisOf(direction).start(direction.sign());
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

    /** Faces the way the entity now goes. Standing still keeps the last facing. */
    private void turn() {
        int across = getHorizontalDirection();
        int upDown = getVerticalDirection();
        if (across != 0 && (horizontalPriority || upDown == 0)) {
            facing = across < 0 ? Direction.LEFT : Direction.RIGHT;
        } else if (upDown != 0) {
            facing = upDown < 0 ? Direction.UP : Direction.DOWN;
        }
    }

    int getHorizontalDirection() {
        return horizontal.getDirection();
    }

    int getVerticalDirection() {
        return vertical.getDirection();
    }

    boolean isResting() {
        return getHorizontalDirection() == 0 && getVerticalDirection() == 0;
    }

    boolean isRunning() {
        return running;
    }

    /** Returns the way the entity goes, or went last. */
    Direction getFacing() {
        return facing;
    }
}
