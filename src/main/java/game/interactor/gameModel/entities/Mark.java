package game.interactor.gameModel.entities;

/**
 * A place a mob marks, which every computer shows: where it aims, or where it is about to be.
 *
 * <p>A place on the ground is drawn as high as what stands there: on its terrace, or in the air.
 * The mob that marks it says how high, as only it knows what it aims at; the mark is drawn from
 * the mob, as high as the mob is drawn.
 *
 * @param kind what the mark means, which says how it is shown
 * @param x the place, in world pixels
 * @param y the place, in world pixels
 * @param height how high above the ground's level the place is drawn, in pixels: the elevation
 *     of whom it marks
 * @param width how wide the way to the place is, in pixels, for a mark of a way hit all along
 *     it; 0 for the others
 */
public record Mark(Kind kind, double x, double y, double height, double width) {

    /** A mark of a place, or of a line to it. */
    public Mark(Kind kind, double x, double y, double height) {
        this(kind, x, y, height, 0);
    }

    /** What a mark means. */
    public enum Kind {
        /** Aiming at the place, still following its target: a thin line to it. */
        AIM,
        /** Aim locked the way of the place: a line that thickens, as far as the shot reaches. */
        LOCK,
        /** A beam fired the way of the place, as far as it reaches. */
        BEAM,
        /** A shadow on the place, where the mob is about to appear. */
        SHADOW,
        /** A thrust the way of the place, hitting everyone as far and as wide as it is drawn. */
        THRUST
    }
}
