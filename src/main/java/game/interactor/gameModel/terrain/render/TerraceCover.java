package game.interactor.gamemodel.terrain.render;

import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Finds where raised tiles in front of a character hide them. The terrain is painted under
 * everyone, but a tile standing higher than a character's feet, in a row nearer the bottom of the
 * screen, is lifted up the screen over the character's lower part: those tiles' pixels are cut out
 * of the painted chunks, to draw over the character again.
 */
public final class TerraceCover {

  private static final int BLOCK = Ground.BLOCK_PX;
  private static final int STEP = Ground.STEP_PX;

  /**
   * How many rows in front to look at: a tile lifted by every level the terrain has (about 16)
   * reaches no further back than this.
   */
  private static final int ROWS_IN_FRONT = 10;

  private TerraceCover() {}

  /**
   * Returns the pieces of terrain to draw over a character, where raised tiles in front hide them.
   *
   * @param character the character, placed by the middle of its feet as drawn
   * @param elevation how high the character's feet are above the lowest ground, in pixels
   * @param heights the ground's height at each tile, in levels
   * @param chunkImages the painted chunks, each placed by its middle and its chunk's bottom edge
   * @return the pieces, each placed by its middle and bottom edge; none if nothing hides them
   */
  public static List<RenderableItem> over(
      RenderableItem character, double elevation, Ground heights,
      List<RenderableItem> chunkImages) {
    int feetY = character.y();
    int width = character.texture().getWidth();
    int left = character.x() - width / 2;
    int right = left + width;
    int top = feetY + character.texture().getHeight();
    int row = Ground.tileAt(feetY - elevation);

    List<RenderableItem> covers = new ArrayList<>();
    for (int column = Math.floorDiv(left, BLOCK); column * BLOCK < right; column++) {
      int coverLeft = Math.max(left, column * BLOCK);
      int coverRight = Math.min(right, (column + 1) * BLOCK);
      // The highest top among the hiding tiles in this column: everything below it, down to the
      // feet, is those tiles or what stands further in front of them.
      int coverTop = feetY;
      for (int front = row - 1; front >= row - ROWS_IN_FRONT; front--) {
        int lift = heights.heightAt(column, front) * STEP;
        int tileTop = front * BLOCK + lift + BLOCK;
        if (lift > elevation && Math.min(tileTop, top) > coverTop) {
          coverTop = Math.min(tileTop, top);
        }
      }
      if (coverTop > feetY) {
        covers.addAll(cut(chunkImages, coverLeft, coverRight, feetY, coverTop));
      }
    }
    return covers;
  }

  /**
   * Cuts a world rectangle out of every painted chunk that reaches it, in the order the chunks are
   * drawn, so that the pieces drawn in that order look like the terrain does there.
   */
  private static List<RenderableItem> cut(
      List<RenderableItem> chunkImages, int left, int right, int bottom, int top) {
    List<RenderableItem> pieces = new ArrayList<>();
    for (RenderableItem chunk : chunkImages) {
      BufferedImage image = chunk.texture().getImage();
      int imageLeft = chunk.x() - image.getWidth() / 2;
      int imageTop = chunk.y() + image.getHeight();
      int pieceLeft = Math.max(left, imageLeft);
      int pieceRight = Math.min(right, imageLeft + image.getWidth());
      int pieceBottom = Math.max(bottom, chunk.y());
      int pieceTop = Math.min(top, imageTop);
      if (pieceLeft < pieceRight && pieceBottom < pieceTop) {
        int width = pieceRight - pieceLeft;
        int height = pieceTop - pieceBottom;
        BufferedImage piece =
            image.getSubimage(pieceLeft - imageLeft, imageTop - pieceTop, width, height);
        pieces.add(
            new RenderableItem(new Texture(piece, width, height), pieceLeft + width / 2,
            pieceBottom));
      }
    }
    return pieces;
  }
}
