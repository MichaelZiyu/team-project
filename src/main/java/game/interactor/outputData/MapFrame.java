package game.interactor.outputdata;

/**
 * What part of the world a map shows: the world point in its middle, and its size on the screen.
 *
 * @param centreX the world point in the middle of the map, across, in world pixels
 * @param centreY the world point in the middle of the map, up, in world pixels
 * @param width the map's width, in pixels
 * @param height the map's height, in pixels
 */
public record MapFrame(double centreX, double centreY, int width, int height) {

  /** Returns the same map, its middle moved to another world point. */
  public MapFrame centredOn(double x, double y) {
    return new MapFrame(x, y, width, height);
  }
}
