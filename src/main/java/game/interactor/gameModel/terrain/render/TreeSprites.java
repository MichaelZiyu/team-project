package game.interactor.gameModel.terrain.render;

import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.terrain.TerrainCoordinates;
import game.interactor.gameModel.terrain.Tree;
import game.interactor.gameModel.terrain.Trees;
import game.interactor.outputData.RenderableData.RenderableItem;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The trees around the camera, as pictures that stand among the characters.
 *
 * <p>Each tree has a depth: the middle of its trunk's tile. Whoever stands nearer the bottom of
 * the screen than that is in front of the tree, and whoever stands further up is behind it, so
 * trees and characters are drawn together, sorted by depth. A tree with someone behind it whom it
 * covers fades to {@link #SEE_THROUGH_OPACITY}, so they can still be seen, and back to solid once
 * it no longer covers anyone; both fades take a moment. Ported from the terrain preview's
 * TreeScene, which split the trees around one player; this works for any number of characters.
 */
public final class TreeSprites {

  /** A tree's picture, and the depth to sort it among the characters by. */
  public record Sprite(RenderableItem item, int depthY) {}

  /** How solid a tree is while it covers someone behind it. */
  static final double SEE_THROUGH_OPACITY = 0.55;

  /** How fast a tree fades out or in, as a share of the change per second. */
  static final double FADE_PER_SECOND = 3;

  /** How far past the view's edges to look for trees, in pixels: a tall tree's full height. */
  static final int MARGIN_PX = 512;

  private static final int BLOCK = TerrainCoordinates.BLOCK_SIZE_PX;

  private final Trees trees;
  private final TreePainter painter;
  private final int viewWidthPx;
  private final int viewHeightPx;
  private final Map<Tree, Shown> shown = new HashMap<>();

  /**
   * Creates the trees' pictures.
   *
   * @param trees where trees grow
   * @param painter paints them
   * @param viewWidthPx the view's width, in pixels
   * @param viewHeightPx the view's height, in pixels
   */
  public TreeSprites(Trees trees, TreePainter painter, int viewWidthPx, int viewHeightPx) {
    this.trees = trees;
    this.painter = painter;
    this.viewWidthPx = viewWidthPx;
    this.viewHeightPx = viewHeightPx;
  }

  /**
   * Returns the trees around the camera, each faded as far as it has got towards see-through if
   * it covers a character behind it, or towards solid if not.
   *
   * @param cameraX the camera's x position, in world pixels
   * @param cameraY the camera's y position, in world pixels
   * @param characters the characters, placed by their middle and their feet
   * @param saturation how much colour the trees keep, from 0 (grey) to 1, as under a cloudy sky
   * @param seconds how long since the last time, in seconds, for the fades
   * @return the trees' pictures and depths
   */
  public List<Sprite> around(
      double cameraX,
      double cameraY,
      List<RenderableItem> characters,
      double saturation,
      double seconds) {
    int minX = TerrainCoordinates.pixelToBlock(cameraX - viewWidthPx / 2.0 - MARGIN_PX);
    int maxX = TerrainCoordinates.pixelToBlock(cameraX + viewWidthPx / 2.0 + MARGIN_PX);
    int minY = TerrainCoordinates.pixelToBlock(cameraY - viewHeightPx / 2.0 - MARGIN_PX);
    int maxY = TerrainCoordinates.pixelToBlock(cameraY + viewHeightPx / 2.0 + MARGIN_PX);
    List<Tree> near = trees.within(minX, minY, maxX, maxY);
    shown
        .keySet()
        .removeIf(
            tree ->
                tree.blockX() < minX
                    || tree.blockX() > maxX
                    || tree.blockY() < minY
                    || tree.blockY() > maxY);
    List<Sprite> sprites = new ArrayList<>();
    for (Tree tree : near) {
      Shown picture = shown.computeIfAbsent(tree, Shown::new);
      boolean coversSomeone = false;
      for (RenderableItem character : characters) {
        coversSomeone |= character.y() >= picture.depthY() && picture.covers(character);
      }
      picture.fadeTowards(coversSomeone ? SEE_THROUGH_OPACITY : 1, saturation, seconds);
      sprites.add(new Sprite(picture.item(), picture.depthY()));
    }
    return sprites;
  }

  /** One tree's picture, placed by its middle and its bottom edge, and how faded it is. */
  private final class Shown {

    private final Tree tree;
    private final int[] bounds;
    private double opacity = 1;
    private double shownOpacity = Double.NaN;
    private double shownSaturation = Double.NaN;
    private RenderableItem item;

    Shown(Tree tree) {
      this.tree = tree;
      this.bounds = TreePainter.bounds(tree.shape());
    }

    /** Returns the depth characters are compared with: the middle of the trunk's tile, as drawn. */
    int depthY() {
      return TerrainCoordinates.blockToPixel(tree.blockY())
          + tree.groundHeight() * TileRenderable.STEP_HEIGHT_PX
          + BLOCK / 2;
    }

    int centreX() {
      return TerrainCoordinates.blockToPixel(tree.blockX()) + BLOCK / 2;
    }

    int bottomY() {
      return depthY() - BLOCK / 2 + bounds[0];
    }

    int width() {
      return TreePainter.width(tree.shape());
    }

    /** Returns whether the tree's picture overlaps a character's. */
    boolean covers(RenderableItem character) {
      double left = centreX() - width() / 2.0;
      double bottom = bottomY();
      double halfWidth = character.texture().getWidth() / 2.0;
      return character.x() + halfWidth > left
          && character.x() - halfWidth < left + width()
          && character.y() + character.texture().getHeight() > bottom
          && character.y() < bottom + bounds[1];
    }

    /**
     * Moves the opacity a step towards a target, repainting only when it, or the trees' colour,
     * visibly changes.
     */
    void fadeTowards(double target, double saturation, double seconds) {
      double step = FADE_PER_SECOND * seconds;
      opacity += Math.max(-step, Math.min(step, target - opacity));
      double rounded = Math.round(opacity * 20) / 20.0;
      double colour = Math.round(Math.max(0, Math.min(1, saturation)) * 20) / 20.0;
      if (item == null || rounded != shownOpacity || colour != shownSaturation) {
        shownOpacity = rounded;
        shownSaturation = colour;
        BufferedImage image = painter.paint(tree.shape(), rounded, colour);
        Texture texture = new Texture(image, image.getWidth(), image.getHeight());
        item = new RenderableItem(texture, centreX(), bottomY());
      }
    }

    RenderableItem item() {
      return item;
    }
  }
}
