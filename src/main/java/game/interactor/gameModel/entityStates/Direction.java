package game.interactor.gameModel.entityStates;

/** A way an entity can walk, face or attack, as seen on the screen. */
public enum Direction {
    UP,
    DOWN,
    LEFT,
    RIGHT;

    /** Returns which way this goes across the world: 1 right, -1 left, 0 neither. */
    public int x() {
        return isHorizontal() ? sign() : 0;
    }

    /** Returns which way this goes up the world: 1 up, -1 down, 0 neither. */
    public int y() {
        return isHorizontal() ? 0 : -sign();
    }

    boolean isHorizontal() {
        return this == LEFT || this == RIGHT;
    }

    /** Returns this direction's sign on its axis: up and left are negative. */
    int sign() {
        return this == UP || this == LEFT ? -1 : 1;
    }
}
