package game.interactor.gamemodel.terrain.render;

import java.awt.Graphics2D;

/**
 * One drawable piece of terrain (a tile top, face step, sunlight or shade overlay, shadow, rim or
 * occlusion) that says where it goes and paints itself, so {@link ChunkPainter} can put it straight
 * into a chunk image.
 *
 * <p>A piece is placed like everything the game draws: by the middle of its bottom edge, in world
 * pixels with y pointing up.
 */
public interface TerrainPiece {

  /**
   * Returns the middle of the piece's bottom edge, across.
   *
   * @return x, in world pixels
   */
  int getX();

  /**
   * Returns the piece's bottom edge.
   *
   * @return y, in world pixels, pointing up
   */
  int getY();

  /**
   * Returns how wide the piece is.
   *
   * @return its width, in pixels
   */
  int getWidth();

  /**
   * Returns how tall the piece is.
   *
   * @return its height, in pixels
   */
  int getHeight();

  /**
   * Returns the folder of this piece's image, relative to the textures root.
   *
   * @return a folder such as {@code "grass"}, or {@code null} for a piece that is
   *     drawn as a shape instead of from an image
   */
  String imageFolder();

  /**
   * Paints this piece into an image, such as a chunk image.
   *
   * <p>By default this draws the piece's image at its size. Pieces drawn as shapes override it.
   *
   * @param g the graphics to paint with
   * @param x where the piece's left edge goes, in image pixels
   * @param y where the piece's top edge goes, in image pixels (y down)
   * @param images where piece images are loaded from
   */
  default void paintOnto(Graphics2D g, int x, int y, TerrainImages images) {
    g.drawImage(images.get(imageFolder()), x, y, getWidth(), getHeight(), null);
  }
}
