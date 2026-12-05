package game.interactor.gameModel;

import java.util.List;

/**
 * The eight ways something can be made or go, aslant too, for the pictures drawn each way: they
 * are named after them, counterclockwise from the right.
 */
public final class EightWays {

    /** The ways' names, counterclockwise from the right. */
    public static final List<String> NAMES = List.of(
            "right", "upright", "up", "upleft", "left", "downleft", "down", "downright");

    private EightWays() {
    }

    /**
     * Returns which of the eight ways is nearest to a direction.
     *
     * @param right how much of the direction is to the right
     * @param up how much of it is up
     * @return its place in {@link #NAMES}
     */
    public static int nearest(double right, double up) {
        return Math.floorMod((int) Math.round(Math.atan2(up, right) / (Math.PI / 4)), NAMES.size());
    }
}
