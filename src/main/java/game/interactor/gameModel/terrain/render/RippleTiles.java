package game.interactor.gameModel.terrain.render;

import game.interactor.gameModel.core.Texture;
import game.interactor.outputData.RenderableData.RenderableItem;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The moving ripples over the water: the current frame of {@link WaterRipples}, tiled across the
 * view.
 *
 * <p>The tiles go just above the water's colour and below the terrain, whose solid tiles hide them
 * everywhere but the water, and whose shadows still fall across them. They are fixed to the world,
 * on a grid of {@link WaterRipples#TILE_PX}, so the ripples stay put as the camera moves. Which
 * frame shows depends only on the time asked for, so the animation runs at the same speed however
 * often the game draws.
 */
public final class RippleTiles {

  /** How far the tiles reach past each edge of the view, in pixels. */
  static final int MARGIN_PX = 64;

  private static final int TILE = WaterRipples.TILE_PX;

  private final int viewWidthPx;
  private final int viewHeightPx;

  /** Worked out in the background, as it takes a moment. */
  private final CompletableFuture<WaterRipples> ripples;

  /** Each frame as a texture; made once the ripples are ready. */
  private Texture[] frames;

  /**
   * Creates the tiles for the game's shared ripples.
   *
   * @param viewWidthPx the view's width, in pixels
   * @param viewHeightPx the view's height, in pixels
   */
  public RippleTiles(int viewWidthPx, int viewHeightPx) {
    this(viewWidthPx, viewHeightPx, WaterRipples.shared());
  }

  /**
   * Creates the tiles for some ripples.
   *
   * @param viewWidthPx the view's width, in pixels
   * @param viewHeightPx the view's height, in pixels
   * @param ripples the ripples, once they are ready
   */
  RippleTiles(int viewWidthPx, int viewHeightPx, CompletableFuture<WaterRipples> ripples) {
    this.viewWidthPx = viewWidthPx;
    this.viewHeightPx = viewHeightPx;
    this.ripples = ripples;
  }

  /**
   * Returns whether the animation is ready to show.
   *
   * @return {@code false} while it is still being worked out
   */
  public boolean isReady() {
    return ripples.isDone() && !ripples.isCompletedExceptionally();
  }

  /**
   * Returns the tiles covering the view around the camera, showing the frame for a moment.
   *
   * @param cameraX the camera's x position, in world pixels
   * @param cameraY the camera's y position, in world pixels
   * @param seconds the running time, in seconds
   * @return the tiles, placed in the world; none while the animation is not ready
   */
  public List<RenderableItem> around(double cameraX, double cameraY, double seconds) {
    int left = (int) Math.floor(cameraX - viewWidthPx / 2.0 - MARGIN_PX);
    int right = (int) Math.ceil(cameraX + viewWidthPx / 2.0 + MARGIN_PX);
    int bottom = (int) Math.floor(cameraY - viewHeightPx / 2.0 - MARGIN_PX);
    int top = (int) Math.ceil(cameraY + viewHeightPx / 2.0 + MARGIN_PX);
    return covering(left, bottom, right - left, top - bottom, seconds);
  }

  /**
   * Returns the tiles covering a fixed area of the world, showing the frame for a moment. Being on
   * the world's grid, they may reach a little past it.
   *
   * @param leftPx the world x of the area's left edge, in pixels
   * @param bottomPx the world y of its bottom edge, in pixels
   * @param widthPx its width, in pixels
   * @param heightPx its height, in pixels
   * @param seconds the running time, in seconds
   * @return the tiles, placed in the world; none while the animation is not ready
   */
  public List<RenderableItem> covering(
      int leftPx, int bottomPx, int widthPx, int heightPx, double seconds) {
    if (!isReady()) {
      return List.of();
    }
    Texture frame = frames()[WaterRipples.frameNumberAt(seconds)];
    int left = leftPx;
    int right = leftPx + widthPx;
    int bottom = bottomPx;
    int top = bottomPx + heightPx;
    List<RenderableItem> tiles = new ArrayList<>();
    for (int y = Math.floorDiv(top, TILE) * TILE; y + TILE > bottom; y -= TILE) {
      for (int x = Math.floorDiv(left, TILE) * TILE; x < right; x += TILE) {
        tiles.add(new RenderableItem(frame, x + TILE / 2, y));
      }
    }
    return tiles;
  }

  private Texture[] frames() {
    if (frames == null) {
      WaterRipples animation = ripples.join();
      Texture[] made = new Texture[WaterRipples.FRAMES];
      for (int i = 0; i < made.length; i++) {
        made[i] = new Texture(animation.frame(i), TILE, TILE);
      }
      frames = made;
    }
    return frames;
  }
}
