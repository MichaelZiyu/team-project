package game.interactor.gamemodel.worldmap;

import game.interactor.gamemodel.terrain.TerrainCoordinates;

/**
 * What part of the world a map shows, and how big: the world point in its middle, its size in
 * pixels and how many pixels a block takes up. Up the world is up the map.
 *
 * @param centreX the world point in the middle of the map, across, in world pixels
 * @param centreY the world point in the middle of the map, up, in world pixels
 * @param width the map's width, in pixels
 * @param height the map's height, in pixels
 * @param pixelsPerBlock how many of the map's pixels a block takes up each way
 */
public record MapView(double centreX, double centreY, int width, int height, int pixelsPerBlock) {

  private static final int BLOCK = TerrainCoordinates.BLOCK_SIZE_PX;

  /** Returns where the left edge of the world's block 0 is on the map, a whole pixel. */
  int originX() {
    return (int) Math.round(width / 2.0 - centreX / BLOCK * pixelsPerBlock);
  }

  /** Returns where the bottom edge of the world's block 0 is on the map, a whole pixel. */
  int originY() {
    return (int) Math.round(height / 2.0 + centreY / BLOCK * pixelsPerBlock);
  }

  /** Returns where a point of the world is across the map, in pixels from its left edge. */
  public double toMapX(double worldX) {
    return originX() + worldX / BLOCK * pixelsPerBlock;
  }

  /** Returns where a point of the world is down the map, in pixels from its top edge. */
  public double toMapY(double worldY) {
    return originY() - worldY / BLOCK * pixelsPerBlock;
  }

  /** Returns the leftmost block the map shows any of. */
  public int firstBlockX() {
    return Math.floorDiv(-originX(), pixelsPerBlock);
  }

  /** Returns the rightmost block the map shows any of. */
  public int lastBlockX() {
    return Math.floorDiv(width - 1 - originX(), pixelsPerBlock);
  }

  /** Returns the lowest block, down the world, the map shows any of. */
  public int firstBlockY() {
    return Math.floorDiv(originY() - height, pixelsPerBlock);
  }

  /** Returns the highest block, up the world, the map shows any of. */
  public int lastBlockY() {
    return Math.floorDiv(originY() - 1, pixelsPerBlock);
  }
}
