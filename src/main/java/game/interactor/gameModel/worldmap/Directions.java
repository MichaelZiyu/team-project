package game.interactor.gamemodel.worldmap;

/** Scores how well something lies a way from something else, to find the next one that way. */
final class Directions {

  /** How far aside of straight that way something may be, for each pixel it is that way. */
  private static final double WIDEST = 1.5;

  private Directions() {
  }

  /**
   * Returns how good a choice something is, going a way: lower is better, nearer and straighter.
   *
   * @param dx how far right of where one goes from it is, in world pixels
   * @param dy how far up of where one goes from it is, in world pixels
   * @param right 1 to go right, -1 left, 0 neither
   * @param up 1 to go up, -1 down, 0 neither
   * @return the score, or infinity if it is not that way, within 55 degrees or so of straight
   */
  static double score(double dx, double dy, int right, int up) {
    double along = dx * right + dy * up;
    double aside = Math.abs(dx * up - dy * right);
    if (along <= 0 || aside > along * WIDEST) {
      return Double.POSITIVE_INFINITY;
    }
    return along + 2 * aside;
  }
}
