package game.interactor.gameModel.terrain.render;

import common.GameThreads;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.terrain.OverworldGenerator;
import game.interactor.gameModel.terrain.Terrain;
import game.interactor.gameModel.terrain.TerrainCoordinates;
import game.interactor.gameModel.terrain.Trees;
import game.interactor.outputData.RenderableData.RenderableItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;

/**
 * The terrain around the camera, painted a chunk at a time, for the map's layer.
 *
 * <p>Each chunk ({@link TerrainCoordinates#CHUNK_SIZE} tiles square) is painted once into an image
 * ({@link ChunkPainter}) on background threads, nearest the camera first, so the game never waits
 * for painting. Chunks on screen and {@link #renderDistance} beyond are kept painted; chunks
 * further away are let go. When the light changes enough to notice ({@link #noticeablyDifferent}),
 * every chunk is repainted in the new light, and the new images replace the old ones all at once
 * when they are all ready, so the screen never shows two lights at the same time.
 *
 * <p>Call {@link #update} once a game tick; {@link #items} gives the chunks' images to draw, from
 * the back to the front: the water first, under everything, then the terrain from the furthest row
 * to the nearest, so nearer, taller terrain covers what is behind it. Each image is placed like
 * everything the game draws, by the middle of its bottom edge, in world pixels, and is never
 * painted over once handed out.
 */
public final class TerrainChunks {

  /** How many chunks beyond each screen edge are kept painted, ready to scroll into view. */
  public static final int DEFAULT_RENDER_DISTANCE = 1;

  /** How far a chunk's tallest tiles can rise above its bottom edge, in pixels. */
  static final int MAX_LIFT_PX = OverworldGenerator.MAX_HEIGHT * TileRenderable.STEP_HEIGHT_PX;

  /** How far shadows must move, per level, before the chunks are repainted, in pixels. */
  static final double REPAINT_SHADOW_PX = 4;

  /** How much a rim's light or golden glow must change before the chunks are repainted. */
  static final double REPAINT_RIM_LIGHT = 0.08;

  /** How much sunlight or shadow must change before the chunks are repainted. */
  static final double REPAINT_STRENGTH = 0.15;

  /** How much the terrain's colour must change before the chunks are repainted for it. */
  static final double REPAINT_SATURATION = 0.05;

  private static final int CHUNK_PX =
      TerrainCoordinates.CHUNK_SIZE * TerrainCoordinates.BLOCK_SIZE_PX;

  /** A chunk's place, in chunks. */
  private record ChunkKey(int chunkX, int chunkY) {}

  /** The chunks the screen reaches, and the one the camera is in. */
  private record View(int minX, int minY, int maxX, int maxY, int centreX, int centreY) {}

  /** A chunk asked to be painted in a generation of the light. */
  private record Request(ChunkKey chunk, int generation) {}

  /** A chunk painted on a background thread, waiting to be shown. */
  private record Painted(Request request, ChunkImage image) {}

  /** A chunk ready to draw: its terrain, and its water if it has any. */
  private record Shown(int chunkY, int chunkX, RenderableItem terrain, RenderableItem water) {}

  private final ChunkSource source;
  private final Executor executor;
  private final int viewWidthPx;
  private final int viewHeightPx;
  private final int renderDistance;
  private final Queue<Painted> finished = new ConcurrentLinkedQueue<>();
  private final Set<Request> pending = ConcurrentHashMap.newKeySet();
  private final Map<ChunkKey, Shown> displayed = new HashMap<>();
  private final Map<ChunkKey, Shown> staged = new HashMap<>();

  /** The chunks on screen when the two lists below were last worked out. */
  private View view;

  /** The chunks to have painted, nearest the camera first. */
  private List<ChunkKey> wanted = List.of();

  /** The chunks to hold on to once painted; replaced, never changed, as painters read it too. */
  private volatile Set<ChunkKey> keep = Set.of();

  private int shownGeneration;
  private volatile int targetGeneration;
  private TerrainLight targetSun;
  private List<RenderableItem> items = List.of();

  /** How many of the items, at the start, are water. */
  private int waterCount;

  /**
   * Creates the chunks with a given way of painting and running work; used by tests, which paint
   * on the calling thread.
   *
   * @param source paints each chunk
   * @param executor runs painting work, normally on background threads
   * @param viewWidthPx the screen width, in pixels
   * @param viewHeightPx the screen height, in pixels
   * @param renderDistance how many chunks to keep painted beyond each screen edge; at least 0
   * @throws IllegalArgumentException if {@code renderDistance} is negative
   */
  TerrainChunks(
      ChunkSource source, Executor executor, int viewWidthPx, int viewHeightPx,
      int renderDistance) {
    if (renderDistance < 0) {
      throw new IllegalArgumentException("renderDistance must not be negative: " + renderDistance);
    }
    this.source = source;
    this.executor = executor;
    this.viewWidthPx = viewWidthPx;
    this.viewHeightPx = viewHeightPx;
    this.renderDistance = renderDistance;
  }

  /**
   * Creates the chunks of a terrain and the trees on it, painted on the game's background threads.
   *
   * @param terrain the terrain to paint
   * @param trees the trees growing on it, whose shadows fall on it; {@code null} for none
   * @param images loads the terrain's images
   * @param viewWidthPx the screen width, in pixels
   * @param viewHeightPx the screen height, in pixels
   * @return the chunks
   */
  public static TerrainChunks create(
      Terrain terrain, Trees trees, TerrainImages images, int viewWidthPx, int viewHeightPx) {
    return new TerrainChunks(
        new ChunkPainter(terrain, trees, images),
        GameThreads.background(),
        viewWidthPx,
        viewHeightPx,
        DEFAULT_RENDER_DISTANCE);
  }

  /**
   * Brings the chunks up to date around the camera: shows chunks that finished painting, lets go
   * of chunks far off screen, and starts painting chunks coming into view. If the light has changed
   * enough to notice since the chunks were painted, and no repaint is already under way, starts
   * repainting all of them in the new light.
   *
   * @param cameraX the camera's x position, in world pixels
   * @param cameraY the camera's y position, in world pixels
   * @param sun how the terrain is lit now
   */
  public void update(double cameraX, double cameraY, TerrainLight sun) {
    if (targetSun == null) {
      targetSun = sun;
    } else if (!isRelighting() && noticeablyDifferent(sun, targetSun)) {
      targetSun = sun;
      targetGeneration++;
      staged.clear();
    }
    boolean changed = false;
    View now = viewAround(cameraX, cameraY);
    if (!now.equals(view)) {
      view = now;
      wanted = chunksAround(now, renderDistance);
      keep = new HashSet<>(chunksAround(now, renderDistance + 1));
      changed = displayed.keySet().retainAll(keep);
      staged.keySet().retainAll(keep);
    }
    changed |= showFinished();
    requestMissing();
    changed |= showFinished();
    if (isRelighting() && staged.keySet().containsAll(wanted)) {
      displayed.clear();
      displayed.putAll(staged);
      staged.clear();
      shownGeneration = targetGeneration;
      changed = true;
    }
    if (changed) {
      List<Shown> ordered = new ArrayList<>(displayed.values());
      // From the back (furthest row, highest y) to the front.
      ordered.sort(
          Comparator.comparingInt((Shown shown) -> -shown.chunkY())
              .thenComparingInt(Shown::chunkX));
      List<RenderableItem> drawn = new ArrayList<>();
      for (Shown shown : ordered) {
        if (shown.water() != null) {
          drawn.add(shown.water());
        }
      }
      waterCount = drawn.size();
      for (Shown shown : ordered) {
        drawn.add(shown.terrain());
      }
      items = List.copyOf(drawn);
    }
  }

  /**
   * Returns the chunks' images to draw, from the back to the front.
   *
   * @return the water, then the terrain from the furthest row to the nearest
   */
  public List<RenderableItem> items() {
    return items;
  }

  /**
   * Returns how many of {@link #items}, at the start, are water: anything to go between the water
   * and the terrain, such as ripples, goes after them.
   *
   * @return the number of water images
   */
  public int waterCount() {
    return waterCount;
  }

  /**
   * Returns how many chunks are ready to draw.
   *
   * @return the number of chunks shown
   */
  public int displayedCount() {
    return displayed.size();
  }

  /**
   * Returns how many chunks are still being painted.
   *
   * @return the number of chunks asked for but not yet shown
   */
  public int pendingCount() {
    return pending.size();
  }

  /** Returns whether a repaint for a new light is under way. */
  boolean isRelighting() {
    return shownGeneration != targetGeneration;
  }

  /** Starts painting the wanted chunks that are neither painted nor being painted. */
  private void requestMissing() {
    Map<ChunkKey, Shown> painted = isRelighting() ? staged : displayed;
    TerrainLight lighting = targetSun;
    for (ChunkKey chunk : wanted) {
      if (!painted.containsKey(chunk)) {
        Request request = new Request(chunk, targetGeneration);
        if (pending.add(request)) {
          executor.execute(() -> paintInBackground(request, lighting));
        }
      }
    }
  }

  private void paintInBackground(Request request, TerrainLight sun) {
    // The light may have changed, or the camera moved away, while this waited its turn.
    if (request.generation() != targetGeneration || !keep.contains(request.chunk())) {
      pending.remove(request);
      return;
    }
    ChunkKey chunk = request.chunk();
    try {
      finished.add(new Painted(request, source.paint(chunk.chunkX(), chunk.chunkY(), sun)));
    } catch (RuntimeException e) {
      pending.remove(request);
      System.err.println("Could not paint terrain chunk " + chunk + ": " + e);
    }
  }

  private boolean showFinished() {
    boolean changed = false;
    Painted painted;
    while ((painted = finished.poll()) != null) {
      Request request = painted.request();
      pending.remove(request);
      ChunkKey chunk = request.chunk();
      if (!keep.contains(chunk)) {
        continue;
      }
      ChunkImage water = painted.image().waterLayer();
      Shown shown =
          new Shown(chunk.chunkY(), chunk.chunkX(), item(painted.image()),
              water == null ? null : item(water));
      if (request.generation() == shownGeneration) {
        displayed.put(chunk, shown);
        changed = true;
      } else if (request.generation() == targetGeneration) {
        staged.put(chunk, shown);
        if (displayed.putIfAbsent(chunk, shown) == null) {
          changed = true;
        }
      }
    }
    return changed;
  }

  /** Returns a chunk's image placed by the middle of its bottom edge, in world pixels. */
  private static RenderableItem item(ChunkImage chunk) {
    Texture texture =
        new Texture(chunk.image(), chunk.image().getWidth(), chunk.image().getHeight());
    return new RenderableItem(texture, chunk.chunkX() * CHUNK_PX + CHUNK_PX / 2, chunk.bottomPx());
  }

  /**
   * Returns whether two lights differ enough to be worth repainting for: shadows moved by more
   * than {@link #REPAINT_SHADOW_PX} per level, or a rim's brightness or golden glow changed by more
   * than {@link #REPAINT_RIM_LIGHT}, or sunlight changed by more than {@link #REPAINT_STRENGTH}, or
   * reached full strength or nothing, or the terrain's colour faded by more than {@link
   * #REPAINT_SATURATION} or came back in full.
   */
  static boolean noticeablyDifferent(TerrainLight now, TerrainLight painted) {
    if (now.softShadows() != painted.softShadows()
        || now.topGlow() != painted.topGlow()
        || now.faceDarkening() != painted.faceDarkening()) {
      return true;
    }
    if (Math.abs(now.saturation() - painted.saturation()) > REPAINT_SATURATION
        || (now.saturation() == 1) != (painted.saturation() == 1)) {
      return true;
    }
    double moved =
        Math.abs(now.dxPerLevel() - painted.dxPerLevel())
            + Math.abs(now.dyPerLevel() - painted.dyPerLevel());
    double strengthChange =
        Math.max(
            Math.abs(now.sunlight() - painted.sunlight()),
            Math.abs(now.shadowStrength() - painted.shadowStrength()));
    boolean reachedLimit =
        strengthChange > 0
            && (now.sunlight() == 0 || now.sunlight() == 1 || now.shadowStrength() == 0);
    double rimChange = 0;
    for (Edge edge : Edge.values()) {
      rimChange = Math.max(rimChange, Math.abs(now.edgeLight(edge) - painted.edgeLight(edge)));
      rimChange = Math.max(rimChange, Math.abs(now.edgeGlow(edge) - painted.edgeGlow(edge)));
    }
    return moved > REPAINT_SHADOW_PX
        || rimChange > REPAINT_RIM_LIGHT
        || strengthChange > REPAINT_STRENGTH
        || reachedLimit;
  }

  private View viewAround(double cameraX, double cameraY) {
    return new View(
        toChunk(cameraX - viewWidthPx / 2.0),
        // Tiles below the screen are drawn lifted up into it, by up to their height.
        toChunk(cameraY - viewHeightPx / 2.0 - MAX_LIFT_PX),
        toChunk(cameraX + viewWidthPx / 2.0),
        toChunk(cameraY + viewHeightPx / 2.0),
        toChunk(cameraX),
        toChunk(cameraY));
  }

  /** Returns the chunks in a view and a border around it, nearest the camera first. */
  private static List<ChunkKey> chunksAround(View view, int border) {
    List<ChunkKey> chunks = new ArrayList<>();
    for (int chunkY = view.minY() - border; chunkY <= view.maxY() + border; chunkY++) {
      for (int chunkX = view.minX() - border; chunkX <= view.maxX() + border; chunkX++) {
        chunks.add(new ChunkKey(chunkX, chunkY));
      }
    }
    // So what the player is looking at is painted first.
    chunks.sort(
        Comparator.comparingInt(
            chunk ->
                Math.abs(chunk.chunkX() - view.centreX())
                    + Math.abs(chunk.chunkY() - view.centreY())));
    return chunks;
  }

  /** Returns the chunk containing a world pixel coordinate. */
  private static int toChunk(double px) {
    return Math.floorDiv(TerrainCoordinates.pixelToBlock(px), TerrainCoordinates.CHUNK_SIZE);
  }
}
