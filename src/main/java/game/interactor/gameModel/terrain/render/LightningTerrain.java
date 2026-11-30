package game.interactor.gameModel.terrain.render;

import game.interactor.gameModel.Texture;
import game.interactor.gameModel.terrain.Terrain;
import game.interactor.gameModel.terrain.TerrainCoordinates;
import game.interactor.gameModel.terrain.Trees;
import game.interactor.outputData.RenderableData.RenderableItem;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * The terrain as a lightning strike lights it, shown over the usual terrain for the split second
 * of a strike.
 *
 * <p>A strike is too short to repaint the terrain when it happens, so the strike's picture is
 * painted ahead of time: {@link #prepare} paints the area around the camera, lit by the strike
 * ({@link TerrainLight#lightningStrike}), on a background thread. {@link #isReadyFor} says whether
 * that picture is done and still covers the view; the strike should wait until it is. While
 * {@link #setShowing} is on, {@link #items} gives the picture, to draw just above the usual
 * terrain. In the strike's glare the water turns as dark as the sides of the blocks, and only its
 * ripples catch the light. Ported from the terrain preview.
 */
public final class LightningTerrain {

  /** Paints a rectangle of terrain; lets tests replace the painter. */
  @FunctionalInterface
  interface AreaSource {

    /**
     * Paints a rectangle of tiles.
     *
     * @param firstX the left column, in blocks
     * @param firstY the bottom row, in blocks
     * @param widthBlocks how many columns
     * @param heightBlocks how many rows
     * @param light the light to paint in
     * @return the painted area
     */
    AreaImage paint(int firstX, int firstY, int widthBlocks, int heightBlocks, TerrainLight light);
  }

  /** A painted strike picture, the light it was painted in, and the tiles it covers. */
  private record Prepared(
      TerrainLight light, int minX, int minY, int maxX, int maxY, AreaImage area) {}

  /**
   * Extra tiles painted around the view on every side, so the camera can move a little between
   * the picture being painted and the strike.
   */
  static final int MARGIN_BLOCKS = 4;

  /** The most times the ripples are laid over each other in the brightest strike. */
  static final int MAX_RIPPLE_LAYERS = 4;

  private final AreaSource source;
  private final Executor executor;
  private final int viewWidthPx;
  private final int viewHeightPx;

  /** The ripples over the strike's water; null in tests, which leave them out. */
  private final RippleTiles ripples;

  /** The newest picture finished; written by the painting thread. */
  private volatile Prepared ready;

  /** Whether a picture is being painted right now; written by both threads. */
  private volatile boolean painting;

  /** The strike last asked for. */
  private TerrainLight requested;

  /** The picture showing, or null when none is. */
  private Prepared showing;

  /** The picture last shown, and its images, reused for its flicker. */
  private Prepared shown;
  private RenderableItem shownTerrain;
  private RenderableItem shownWater;

  /**
   * Creates strike pictures of the terrain and the shadows its trees throw in the flash, painted
   * on their own background thread.
   *
   * @param terrain the terrain to paint
   * @param trees the trees growing on it
   * @param images the terrain's images
   * @param viewWidthPx the view's width, in pixels
   * @param viewHeightPx the view's height, in pixels
   */
  public LightningTerrain(
      Terrain terrain, Trees trees, TerrainImages images, int viewWidthPx, int viewHeightPx) {
    this(
        new ChunkPainter(terrain, trees, images)::paintArea,
        Executors.newSingleThreadExecutor(
            task -> {
              Thread thread = new Thread(task, "terrain-lightning");
              thread.setDaemon(true);
              return thread;
            }),
        viewWidthPx,
        viewHeightPx,
        new RippleTiles(viewWidthPx, viewHeightPx));
  }

  /**
   * Creates strike pictures with a given way of painting and running work.
   *
   * @param source paints an area
   * @param executor runs painting work, normally on a background thread
   * @param viewWidthPx the view's width, in pixels
   * @param viewHeightPx the view's height, in pixels
   * @param ripples the ripples over the strike's water, or null for none
   */
  LightningTerrain(
      AreaSource source,
      Executor executor,
      int viewWidthPx,
      int viewHeightPx,
      RippleTiles ripples) {
    this.source = source;
    this.executor = executor;
    this.viewWidthPx = viewWidthPx;
    this.viewHeightPx = viewHeightPx;
    this.ripples = ripples;
  }

  /**
   * Starts painting the area around the camera lit by a strike, unless a picture for that strike
   * is already painted, or being painted, and covers the view.
   *
   * @param strike the strike's light
   * @param cameraX the camera's x position, in world pixels
   * @param cameraY the camera's y position, in world pixels
   */
  public void prepare(TerrainLight strike, double cameraX, double cameraY) {
    if (strike.equals(requested) && (painting || isReadyFor(strike, cameraX, cameraY))) {
      return;
    }
    requested = strike;
    painting = true;
    int[] view = viewBlocks(cameraX, cameraY);
    int minX = view[0] - MARGIN_BLOCKS;
    int minY = view[1] - MARGIN_BLOCKS;
    int maxX = view[2] + MARGIN_BLOCKS;
    int maxY = view[3] + MARGIN_BLOCKS;
    executor.execute(
        () -> {
          try {
            AreaImage area = source.paint(minX, minY, maxX - minX + 1, maxY - minY + 1, strike);
            ready = new Prepared(strike, minX, minY, maxX, maxY, area);
          } catch (RuntimeException e) {
            System.err.println("Could not paint the lightning terrain: " + e);
          } finally {
            painting = false;
          }
        });
  }

  /**
   * Returns whether a picture for this strike is painted and covers the view.
   *
   * @param strike the strike's light
   * @param cameraX the camera's x position, in world pixels
   * @param cameraY the camera's y position, in world pixels
   * @return {@code true} if the strike can be shown now
   */
  public boolean isReadyFor(TerrainLight strike, double cameraX, double cameraY) {
    Prepared picture = ready;
    if (picture == null || !picture.light().equals(strike)) {
      return false;
    }
    int[] view = viewBlocks(cameraX, cameraY);
    return view[0] >= picture.minX()
        && view[1] >= picture.minY()
        && view[2] <= picture.maxX()
        && view[3] <= picture.maxY();
  }

  /**
   * Shows or hides the strike picture. It is only shown if one is painted.
   *
   * @param show {@code true} for the instant of the strike
   */
  public void setShowing(boolean show) {
    Prepared picture = ready;
    showing = show ? picture : null;
  }

  /**
   * Returns whether the strike picture is showing.
   *
   * @return {@code true} while it covers the usual terrain
   */
  public boolean isShowing() {
    return showing != null;
  }

  /**
   * Returns the picture's images, from the back to the front: the darkened water, the ripples
   * glaring in the strike's light, then the lit terrain, so that only the ripples catch the light
   * and the strike's shadows still fall across them.
   *
   * @param seconds the running time, in seconds, for the ripples
   * @return the images, placed in the world; none while no picture is showing
   */
  public List<RenderableItem> items(double seconds) {
    Prepared picture = showing;
    if (picture == null) {
      return List.of();
    }
    if (picture != shown) {
      shown = picture;
      AreaImage area = picture.area();
      shownTerrain = item(area.image(), area.leftPx(), area.bottomPx());
      shownWater = area.water() == null ? null : item(area.water(), area.leftPx(), area.bottomPx());
    }
    List<RenderableItem> items = new ArrayList<>();
    if (shownWater != null) {
      items.add(shownWater);
      if (ripples != null) {
        AreaImage area = picture.area();
        List<RenderableItem> tiles =
            ripples.covering(
                area.leftPx(),
                area.bottomPx(),
                area.water().getWidth(),
                area.water().getHeight(),
                seconds);
        for (int layer = 0; layer < rippleLayers(picture.light()); layer++) {
          items.addAll(tiles);
        }
      }
    }
    items.add(shownTerrain);
    return items;
  }

  /** How many times to lay the ripples on: more in a stronger strike. */
  static int rippleLayers(TerrainLight strike) {
    double strength = Math.min(1, strike.topGlow() / TerrainLight.STRIKE_TOP_GLOW);
    return 1 + (int) Math.round((MAX_RIPPLE_LAYERS - 1) * strength);
  }

  /**
   * Returns the tiles the view shows around the camera, as {@code {minX, minY, maxX, maxY}} in
   * blocks, including the rows below the view whose tall tiles are lifted into it.
   */
  private int[] viewBlocks(double cameraX, double cameraY) {
    return new int[] {
      TerrainCoordinates.pixelToBlock(cameraX - viewWidthPx / 2.0),
      TerrainCoordinates.pixelToBlock(cameraY - viewHeightPx / 2.0 - TerrainChunks.MAX_LIFT_PX),
      TerrainCoordinates.pixelToBlock(cameraX + viewWidthPx / 2.0),
      TerrainCoordinates.pixelToBlock(cameraY + viewHeightPx / 2.0)
    };
  }

  /** Places a painted picture in the world, by its horizontal middle and bottom edge. */
  private static RenderableItem item(BufferedImage image, int leftPx, int bottomPx) {
    Texture texture = new Texture(image, image.getWidth(), image.getHeight());
    return new RenderableItem(texture, leftPx + image.getWidth() / 2, bottomPx);
  }
}
