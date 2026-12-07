package game.interactor.gamemodel.worldmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.fixtures.SavePoint;
import game.interactor.gamemodel.systems.systemboundaries.WorldSpot;
import game.interactor.gamemodel.terrain.OverworldTerrain;
import game.interactor.gamemodel.terrain.SavePointSites;
import game.interactor.gamemodel.terrain.Trees;
import game.interactor.outputdata.MapFrame;
import game.interactor.outputdata.MapObject;
import game.interactor.outputdata.MapObject.PlayerObject;
import game.interactor.outputdata.MapObject.SavePointObject;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The map the player opens, generated from the world's seed wherever it is moved to. */
class GeneratedAtlasTest {

  private static final long SEED = 42L;
  private static final double BLOCK = 64;

  private Player player;
  private GeneratedAtlas atlas;

  @BeforeEach
  void setUp() {
    player = new Player("me", new TextureFactory());
    player.setLocation(0, 0);
  }

  @AfterEach
  void tearDown() {
    if (atlas != null) {
      atlas.close();
    }
  }

  private GeneratedAtlas open() {
    atlas = GeneratedAtlas.of(SEED, player, new WorldSpot(0, 0), List.of(player));
    return atlas;
  }

  /** Where the game itself puts its save points, as the players arrive at them. */
  private static Set<WorldSpot> gamesSavePoints(int range) {
    OverworldTerrain terrain = OverworldTerrain.fromSeed(SEED);
    SavePointSites sites = new SavePointSites(terrain, new Trees(terrain, SEED), SEED);
    return sites.within(-range, -range, range, range).stream()
        .map(SavePoint::footOf)
        .map(foot -> SavePoint.respawnSpotAt(foot.x(), foot.y()))
        .collect(Collectors.toSet());
  }

  private static void waitFor(BooleanSupplier done) throws InterruptedException {
    long until = System.nanoTime() + 10_000_000_000L;
    while (!done.getAsBoolean()) {
      assertTrue(System.nanoTime() < until, "timed out");
      Thread.sleep(10);
    }
  }

  @Test
  void eachWayItFindsTheNearestOfTheGamesOwnSavePointsWithinAThousandBlocks() {
    Set<WorldSpot> games = gamesSavePoints(2500);
    WorldSpot start = games.stream()
        .min((a, b) -> Double.compare(Math.hypot(a.x(), a.y()), Math.hypot(b.x(), b.y())))
        .orElseThrow();
    SavePointObject from = open().savePointArrivingAt(start);
    int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    for (int[] way : ways) {
      MapObject next = atlas.next(from, way[0], way[1]);
      assertNotNull(next, "save points stand every 50 blocks or so");
      SavePointObject found = (SavePointObject) next;
      assertTrue(games.contains(new WorldSpot(found.arrivalX(), found.arrivalY())),
          "where the game puts one");
      double along = (found.x() - from.x()) * way[0] + (found.y() - from.y()) * way[1];
      assertTrue(along > 0, "that way");
      assertTrue(Math.hypot(found.x() - from.x(), found.y() - from.y()) <= 1000 * BLOCK);
    }
  }

  @Test
  void aSavePointIsLitAndSaysWhoRespawnsThereAsThePlayersDid() {
    WorldSpot spot = gamesSavePoints(200).iterator().next();
    player.lightSavePoint(spot);
    SavePointObject savePoint = open().savePointArrivingAt(spot);
    assertTrue(savePoint.lit());
    assertEquals(List.of("You"), savePoint.respawning());
    player.lightSavePoint(new WorldSpot(spot.x() + 1, spot.y()));
    assertTrue(savePoint.lit(), "as it was when the map was opened");
  }

  @Test
  void aClickChoosesWhatIsDrawnThereOrNothing() {
    MapFrame frame = new MapFrame(0, 0, 400, 300);
    MapObject you = open().objectAt(frame, 201, 149);
    assertTrue(you instanceof PlayerObject mine && mine.local() && mine.name().equals("You"));
    assertNull(atlas.objectAt(frame, -500, -500), "nothing is drawn there");
  }

  @Test
  void itsMiddleStaysWithinItsRangeOfThePlayer() {
    double range = GeneratedAtlas.RANGE_BLOCKS * BLOCK;
    MapFrame far = open().keepInRange(new MapFrame(1e9, -1e9, 400, 300));
    assertEquals(range, far.centreX());
    assertEquals(-range, far.centreY());
    MapFrame near = atlas.keepInRange(new MapFrame(640, 640, 400, 300));
    assertEquals(640, near.centreX());
  }

  @Test
  void itGeneratesTheLandInSightAndForgetsItOnceClosed() throws InterruptedException {
    open();
    BufferedImage image = new BufferedImage(300, 200, BufferedImage.TYPE_INT_RGB);
    MapFrame frame = new MapFrame(100_000, -50_000, 300, 200);
    waitFor(() -> {
      Graphics2D graphics = image.createGraphics();
      atlas.paint(graphics, frame, 0);
      graphics.dispose();
      return atlas.chunksKept() > 0;
    });
    atlas.close();
    assertTrue(atlas.isClosed());
    assertEquals(0, atlas.chunksKept());
    Graphics2D graphics = image.createGraphics();
    atlas.paint(graphics, frame, 0); // Closed: draws what it has, generating nothing more.
    graphics.dispose();
    assertEquals(0, atlas.chunksKept());
  }

  @Test
  void playersInCavesAreNotShown() {
    Player friend = new Player("friend", new TextureFactory());
    friend.setLocation(64, 0);
    friend.setCollidable(false);
    atlas = GeneratedAtlas.of(SEED, player, new WorldSpot(0, 0), List.of(player, friend));
    assertFalse(atlas.next(new PlayerObject("You", 0, 0, true), 1, 0) instanceof PlayerObject);
  }
}
