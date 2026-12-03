package game.interactor.gameModel.entityStates;

/** A way an entity can walk, face or attack, as seen on the screen. */
public enum Direction {
    UP,
    DOWN,
    LEFT,
    RIGHT;

    boolean isHorizontal() {
        return this == LEFT || this == RIGHT;
    }

    /** Returns this direction's sign on its axis: up and left are negative. */
    int sign() {
        return this == UP || this == LEFT ? -1 : 1;
    }
}
