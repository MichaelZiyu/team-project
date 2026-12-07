package game.interactor.gamemodel.worldmap;

import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.entitystates.Direction;
import game.interactor.gamemodel.fixtures.SavePoint;
import game.interactor.gamemodel.systems.systemboundaries.WorldSpot;
import game.interactor.gamemodel.terrain.BlockPos;
import game.interactor.gamemodel.terrain.OverworldTerrain;
import game.interactor.gamemodel.terrain.SavePointSites;
import game.interactor.gamemodel.terrain.TerrainCoordinates;
import game.interactor.gamemodel.terrain.Trees;
import game.interactor.outputdata.MapFrame;
import game.interactor.outputdata.MapObject;
import game.interactor.outputdata.MapObject.PlayerObject;
import game.interactor.outputdata.MapObject.SavePointObject;
import game.interactor.outputdata.WorldAtlas;
import game.settings.GameSettings;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * The map the player opens: the land generated from the world's seed wherever it is moved to,
 * apart from the game's own, with its own caches, which are forgotten once it is closed. Only what
 * is in sight is generated, a chunk at a time on a thread of its own, and only within {@link
 * #RANGE_BLOCKS} of the player. Its players, and which save points are lit, are as they were when
 * it was opened.
 */
public final class GeneratedAtlas implements WorldAtlas {

  /** How many of the map's pixels a block takes up each way. */
  static final int PIXELS_PER_BLOCK = 3;

  /** How far from the player the middle of the map may be moved, in blocks. */
  public static final int RANGE_BLOCKS = 2000;

  /** How far from the one chosen the next one of its kind may be, in blocks. */
  public static final int REACH_BLOCKS = 1000;

  /** How big save points and players are drawn, in pixels. */
  private static final int MARK_SIZE = 16;

  /** How near a point of the map something must be drawn to be chosen there, in pixels. */
  private static final double PICK_PX = 14;

  private static final int BLOCK = TerrainCoordinates.BLOCK_SIZE_PX;

  private final SavePointSites sites;
  private final TerrainMapTiles tiles;
  private final MapPainter painter;
  private final List<Seen> players;
  private final Set<WorldSpot> lit = new HashSet<>();
  private final double homeX;
  private final double homeY;

  /** Which squares' save points are known, as they were found on the map's own thread. */
  private final Map<Long, Optional<BlockPos>> squares = new ConcurrentHashMap<>();

  /** What the map's thread has been asked to work out and has not yet. */
  private final Set<Long> queuedChunks = ConcurrentHashMap.newKeySet();
  private final Set<Long> queuedSquares = ConcurrentHashMap.newKeySet();

  private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
    Thread thread = new Thread(task, "world-map");
    thread.setDaemon(true);
    thread.setPriority(Thread.MIN_PRIORITY);
    return thread;
  });

  /** The chunks last in sight, and a little around them: only those are generated. */
  private volatile int[] wantedChunks = {0, 0, -1, -1};

  private volatile boolean closed;

  /** A player as the map shows them. */
  private record Seen(PlayerObject object, Direction facing, WorldSpot respawn) {}

  private GeneratedAtlas(
      long seed, Player local, WorldSpot localSpot, Collection<? extends Player> everyone) {
    OverworldTerrain terrain = OverworldTerrain.fromSeed(seed);
    Trees trees = new Trees(terrain, seed);
    this.sites = new SavePointSites(terrain, trees, seed);
    this.tiles = new TerrainMapTiles(terrain, trees);
    this.painter = new MapPainter(this::chunkOrLater, MARK_SIZE);
    List<Seen> seen = new ArrayList<>();
    for (Player player : everyone) {
      if (player != local && player.isCollidable()) {
        double[] feet = player.getLocation();
        seen.add(seen(player, new WorldSpot(feet[0], feet[1]), false));
      }
      lit.addAll(player.getLitSavePoints());
    }
    seen.add(seen(local, localSpot, true)); // Drawn over the others.
    this.players = List.copyOf(seen);
    this.homeX = localSpot.x();
    this.homeY = localSpot.y();
  }

  /**
   * Opens a map of a world.
   *
   * @param seed the world's seed, which its land is generated from
   * @param local the player on this computer, around whom it opens
   * @param localSpot where in the overworld the player on this computer is, such as where they
   *     come back up out of a cave they are in
   * @param everyone every player in the world, as they are now; those in caves are not shown
   * @return the map
   */
  public static GeneratedAtlas of(
      long seed, Player local, WorldSpot localSpot, Collection<? extends Player> everyone) {
    return new GeneratedAtlas(seed, local, localSpot, everyone);
  }

  private static Seen seen(Player player, WorldSpot spot, boolean local) {
    double[] respawn = player.getRespawnPoint();
    return new Seen(
        new PlayerObject(local ? "You" : player.getId(), spot.x(), spot.y(), local),
        player.getStateMachine().getFacing(), new WorldSpot(respawn[0], respawn[1]));
  }

  /**
   * Returns the save point that whoever lights comes back to life at a spot.
   *
   * @param arrival where they come back to life at it
   */
  public SavePointObject savePointArrivingAt(WorldSpot arrival) {
    return savePointWithFoot(new WorldSpot(
        arrival.x(), arrival.y() + GameSettings.SAVE_POINT_RESPAWN_OFFSET));
  }

  private SavePointObject savePointWithFoot(WorldSpot foot) {
    WorldSpot arrival = SavePoint.respawnSpotAt(foot.x(), foot.y());
    boolean isLit = lit.contains(arrival);
    SavePointMark mark = SavePointMarks.at(foot, isLit);
    List<String> respawning = new ArrayList<>();
    for (int i = players.size() - 1; i >= 0; i--) { // The local player first.
      Seen player = players.get(i);
      if (player.respawn().equals(arrival)) {
        respawning.add(player.object().name());
      }
    }
    return new SavePointObject(
        mark.x(), mark.y(), arrival.x(), arrival.y(), isLit, respawning);
  }

  @Override
  public double[] home() {
    return new double[] {homeX, homeY};
  }

  @Override
  public double scale() {
    return PIXELS_PER_BLOCK / (double) BLOCK;
  }

  private static MapView viewOf(MapFrame frame) {
    return new MapView(frame.centreX(), frame.centreY(), frame.width(), frame.height(),
        PIXELS_PER_BLOCK);
  }

  @Override
  public void paint(Graphics2D graphics, MapFrame frame, int tick) {
    MapView view = viewOf(frame);
    int size = TerrainCoordinates.CHUNK_SIZE;
    wantedChunks = new int[] {
      Math.floorDiv(view.firstBlockX(), size) - 1, Math.floorDiv(view.firstBlockY(), size) - 1,
      Math.floorDiv(view.lastBlockX(), size) + 1, Math.floorDiv(view.lastBlockY(), size) + 1};
    List<SavePointMark> marks = new ArrayList<>();
    for (SavePointObject savePoint : savePointsIn(view, false)) {
      marks.add(new SavePointMark(savePoint.x(), savePoint.y(), savePoint.lit()));
    }
    List<TravellerMark> travellers = new ArrayList<>();
    for (Seen player : players) {
      travellers.add(new TravellerMark(player.object().x(), player.object().y(),
          player.facing(), player.object().local()));
    }
    painter.paint(graphics, view, marks, travellers, tick);
  }

  /**
   * Returns the save points within sight.
   *
   * @param now whether to find them at once; else those not found yet are found on the map's
   *     thread, and left out until then
   */
  private List<SavePointObject> savePointsIn(MapView view, boolean now) {
    int scatter = GameSettings.SAVE_POINT_SCATTER_BLOCKS;
    List<SavePointObject> found = new ArrayList<>();
    for (int squareX = SavePointSites.squareOf(view.firstBlockX() - scatter - 2);
         squareX <= SavePointSites.squareOf(view.lastBlockX() + scatter); squareX++) {
      for (int squareY = SavePointSites.squareOf(view.firstBlockY() - scatter - 2);
           squareY <= SavePointSites.squareOf(view.lastBlockY() + scatter); squareY++) {
        Optional<BlockPos> site = now ? siteNow(squareX, squareY) : siteOrLater(squareX, squareY);
        if (site != null && site.isPresent()) {
          found.add(savePointWithFoot(SavePoint.footOf(site.get())));
        }
      }
    }
    return found;
  }

  /** Returns a square's save point, finding it now if it is not known yet. */
  private Optional<BlockPos> siteNow(int squareX, int squareY) {
    long key = key(squareX, squareY);
    Optional<BlockPos> site = squares.get(key);
    if (site == null) {
      site = sites.inSquare(squareX, squareY);
      squares.put(key, site);
    }
    return site;
  }

  /** Returns a square's save point if it is known, or else asks the map's thread to find it. */
  private Optional<BlockPos> siteOrLater(int squareX, int squareY) {
    long key = key(squareX, squareY);
    Optional<BlockPos> site = squares.get(key);
    if (site == null && queuedSquares.add(key)) {
      later(() -> {
        try {
          siteNow(squareX, squareY);
        } finally {
          queuedSquares.remove(key);
        }
      });
    }
    return site;
  }

  /** Returns a chunk's picture if it is made, or else asks the map's thread to make it. */
  private BufferedImage chunkOrLater(int chunkX, int chunkY) {
    BufferedImage picture = tiles.made(chunkX, chunkY);
    long key = key(chunkX, chunkY);
    if (picture == null && queuedChunks.add(key)) {
      later(() -> {
        try {
          if (isWanted(chunkX, chunkY)) {
            tiles.chunk(chunkX, chunkY);
          }
        } finally {
          queuedChunks.remove(key);
        }
      });
    }
    return picture;
  }

  /** Returns whether a chunk is in sight, or near it: one moved away from is not generated. */
  private boolean isWanted(int chunkX, int chunkY) {
    int[] wanted = wantedChunks;
    return chunkX >= wanted[0] && chunkY >= wanted[1]
        && chunkX <= wanted[2] && chunkY <= wanted[3];
  }

  private void later(Runnable task) {
    if (closed) {
      return;
    }
    try {
      worker.execute(task);
    } catch (RejectedExecutionException closedMeanwhile) {
      // Closed: nothing more is generated.
    }
  }

  private static long key(int x, int y) {
    return (long) x << 32 | (y & 0xFFFFFFFFL);
  }

  @Override
  public double[] toMap(MapFrame frame, double worldX, double worldY) {
    MapView view = viewOf(frame);
    return new double[] {view.toMapX(worldX), view.toMapY(worldY)};
  }

  @Override
  public MapFrame keepInRange(MapFrame frame) {
    double range = RANGE_BLOCKS * (double) BLOCK;
    return frame.centredOn(
        Math.max(homeX - range, Math.min(homeX + range, frame.centreX())),
        Math.max(homeY - range, Math.min(homeY + range, frame.centreY())));
  }

  /** Returns whether a point is within the map's range of the player. */
  private boolean inRange(double x, double y) {
    double range = RANGE_BLOCKS * (double) BLOCK;
    return Math.abs(x - homeX) <= range && Math.abs(y - homeY) <= range;
  }

  @Override
  public MapObject objectAt(MapFrame frame, double mapX, double mapY) {
    MapView view = viewOf(frame);
    List<MapObject> shown = new ArrayList<>(savePointsIn(view, false));
    for (Seen player : players) {
      shown.add(player.object());
    }
    MapObject nearest = null;
    double nearestGap = PICK_PX;
    for (MapObject object : shown) {
      double gap = Math.hypot(view.toMapX(object.x()) - mapX, view.toMapY(object.y()) - mapY);
      if (gap <= nearestGap) {
        nearest = object;
        nearestGap = gap;
      }
    }
    return nearest;
  }

  @Override
  public MapObject next(MapObject from, int right, int up) {
    return switch (from) {
      case PlayerObject player -> nextPlayer(player, right, up);
      case SavePointObject savePoint -> nextSavePoint(savePoint, right, up);
    };
  }

  private boolean isCandidate(MapObject from, MapObject to) {
    return Math.hypot(to.x() - from.x(), to.y() - from.y()) <= REACH_BLOCKS * (double) BLOCK
        && inRange(to.x(), to.y());
  }

  private MapObject nextPlayer(PlayerObject from, int right, int up) {
    MapObject best = null;
    double bestScore = Double.POSITIVE_INFINITY;
    for (Seen seen : players) {
      PlayerObject player = seen.object();
      if (player.equals(from) || !isCandidate(from, player)) {
        continue;
      }
      double score = Directions.score(player.x() - from.x(), player.y() - from.y(), right, up);
      if (score < bestScore) {
        best = player;
        bestScore = score;
      }
    }
    return best;
  }

  /**
   * Looks through the squares of save points round the one chosen, nearest first, a ring at a
   * time, and stops two rings past the first one found that way: none further could be better.
   */
  private MapObject nextSavePoint(SavePointObject from, int right, int up) {
    int spacing = GameSettings.SAVE_POINT_SPACING_BLOCKS;
    int squareX = SavePointSites.squareOf(TerrainCoordinates.pixelToBlock(from.x()));
    int squareY = SavePointSites.squareOf(TerrainCoordinates.pixelToBlock(from.y()));
    int rings = REACH_BLOCKS / spacing + 1;
    MapObject best = null;
    double bestScore = Double.POSITIVE_INFINITY;
    int foundAt = -1;
    for (int ring = 0; ring <= rings && (foundAt < 0 || ring <= foundAt + 2); ring++) {
      for (int dx = -ring; dx <= ring; dx++) {
        for (int dy = -ring; dy <= ring; dy++) {
          if (Math.max(Math.abs(dx), Math.abs(dy)) != ring
              || Directions.score(dx, dy, right, up) == Double.POSITIVE_INFINITY && ring > 1) {
            continue; // Not on this ring, or a square well aside of that way.
          }
          Optional<BlockPos> site = siteNow(squareX + dx, squareY + dy);
          if (site.isEmpty()) {
            continue;
          }
          SavePointObject savePoint = savePointWithFoot(SavePoint.footOf(site.get()));
          if (savePoint.arrivalX() == from.arrivalX() && savePoint.arrivalY() == from.arrivalY()
              || !isCandidate(from, savePoint)) {
            continue;
          }
          double score = Directions.score(
              savePoint.x() - from.x(), savePoint.y() - from.y(), right, up);
          if (score < bestScore) {
            best = savePoint;
            bestScore = score;
            if (foundAt < 0) {
              foundAt = ring;
            }
          }
        }
      }
    }
    return best;
  }

  @Override
  public void close() {
    closed = true;
    worker.shutdownNow();
    try {
      // A chunk being made when it closed would be kept, if it were forgotten before it is made.
      worker.awaitTermination(1, TimeUnit.SECONDS);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    }
    tiles.forget();
    squares.clear();
    queuedChunks.clear();
    queuedSquares.clear();
  }

  /** Returns whether it was closed; for tests. */
  boolean isClosed() {
    return closed && worker.isShutdown();
  }

  /** Returns how many chunks' pictures it keeps; for tests. */
  int chunksKept() {
    int kept = 0;
    int[] wanted = wantedChunks;
    for (int x = wanted[0]; x <= wanted[2]; x++) {
      for (int y = wanted[1]; y <= wanted[3]; y++) {
        if (tiles.made(x, y) != null) {
          kept++;
        }
      }
    }
    return kept;
  }
}
