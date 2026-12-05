package game.interactor.gameModel;

/** Ways across the picture, as lengths of 1. */
public final class Vectors {

    private Vectors() {
    }

    /**
     * Returns the way from one place to another, for a length of 1.
     *
     * @return how much is across and how much up; across if the places are the same
     */
    public static double[] unit(double fromX, double fromY, double toX, double toY) {
        double across = toX - fromX;
        double up = toY - fromY;
        double length = Math.hypot(across, up);
        return length == 0 ? new double[] {1, 0} : new double[] {across / length, up / length};
    }
}
