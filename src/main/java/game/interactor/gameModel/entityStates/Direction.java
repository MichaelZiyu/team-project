package game.interactor.gameModel.entityStates;

/** A way an entity can walk, face or attack, as seen on the screen. */
public enum Direction {
    UP,
    DOWN,
    LEFT,
    RIGHT;

    /** Returns the one nearest to a way across the world: this far right and this far up. */
    static Direction nearestTo(double right, double up) {
        if (Math.abs(right) > Math.abs(up)) {
            return right < 0 ? LEFT : RIGHT;
        }
        return up < 0 ? DOWN : UP;
    }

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
