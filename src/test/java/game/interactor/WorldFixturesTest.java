package game.interactor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import common.InitializeGameData;
import game.TestStorage;
import game.data.TextureFactory;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.EntityType;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.fixtures.FixtureType;
import game.interactor.gamemodel.fixtures.SavePoint;
import game.interactor.gamemodel.items.weapons.WeaponKind;
import game.interactor.gamemodel.scene.Entities;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.systemboundaries.WorldSpot;
import game.interactor.gamemodel.terrain.BlockPos;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.inputdata.PlayerCommand;
import game.interactor.inputdata.PlayerCommand.OtherCommandType;
import game.interactor.inputdata.TravelCommand;
import game.interactor.inputdata.WorldState;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.RenderableItem;
import game.interactor.outputdata.MapFrame;
import game.interactor.outputdata.MapObject;
import game.interactor.outputdata.TravelOffer;
import game.interactor.outputdata.WorldAtlas;
import game.interactor.outputdata.commands.PlaceCommand;
import game.settings.GameSettings;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Save points to come back to life by and travel between, goo, the game's information and the
 * rest of what is shown on the screen, and weapons cooling down and charging.
 */
class WorldFixturesTest {

  private final TestStorage saves = new TestStorage();
  private World world;

  @BeforeEach
  void startWorld() {
    world = new World(saves, new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
  }

  private static void press(World world, String... keys) {
    for (String key : keys) {
      world.handlePlayerCommand(PlayerCommand.getCommand(key));
    }
  }

  private static void tick(World world, int ticks) {
    for (int i = 0; i < ticks; i++) {
      world.tick();
      world.synchronize(world.getLocalState());
    }
  }

  /** Returns where the save point nearest the world's origin stands: the middle of its foot. */
  private double[] nearestSavePoint() {
    BlockPos site = world.getMap().savePointSites().within(-100, -100, 100, 100).stream()
        .min((a, b) -> Integer.compare(
            Math.abs(a.blockX()) + Math.abs(a.blockY()),
            Math.abs(b.blockX()) + Math.abs(b.blockY())))
        .orElseThrow();
    double middle = site.blockX() + GameSettings.SAVE_POINT_BLOCKS / 2.0;
    return new double[] {middle * Ground.BLOCK_PX, site.blockY() * (double) Ground.BLOCK_PX};
  }

  /** Returns the save point the local player stands by, once it is in the world. */
  private SavePoint savePointBy(Player player) {
    return (SavePoint) InteractiveSystem.findUsable(player).orElseThrow();
  }

  /** The items of the frame's layers fixed to the screen where the game information is. */
  private static List<RenderableItem> inTopLeftCorner(World world) {
    RenderableData frame = world.getSnapshot();
    return frame.layers().stream()
        .filter(RenderableData.Layer::screenFixed)
        .flatMap(layer -> layer.items().stream())
        // At the left edge, under the minimap, which is in the corner itself.
        .filter(item -> item.x() == 8 && item.y() > 8)
        .toList();
  }

  @Test
  void lightingSavePointMakesThePlayerComeBackToLifeThereEvenAfterLoading() {
    Player player = world.getLocalPlayer();
    double[] savePoint = nearestSavePoint();
    player.setLocation(savePoint[0], savePoint[1] - 20);
    tick(world, 1);
    press(world, "+f", "-f");
    tick(world, 60);
    double[] point = {savePoint[0], savePoint[1] - GameSettings.SAVE_POINT_RESPAWN_OFFSET};
    assertArrayEquals(point, player.getRespawnPoint());

    player.setLocation(-3000, 2000);
    player.takeDamage(1000);
    world.tick();
    world.handlePlayerCommand(OtherCommandType.RESPAWN);
    world.tick();
    assertArrayEquals(point, player.getLocation());

    World loaded = saves.saveAndLoad("savepoint", world);
    loaded.getLocalPlayer().setLocation(-3000, 2000);
    loaded.getLocalPlayer().takeDamage(1000);
    loaded.tick();
    loaded.handlePlayerCommand(OtherCommandType.RESPAWN);
    loaded.tick();
    assertArrayEquals(point, loaded.getLocalPlayer().getLocation());
    loaded.tick();
    SavePoint lit = savePointBy(loaded.getLocalPlayer());
    assertTrue(lit.isLit() && !lit.isGilding(), "golden as it is seen again");
  }

  @Test
  void savePointIsLitExactlyWhileSomePlayerInTheWorldLitIt() {
    Player player = world.getLocalPlayer();
    double[] spot = nearestSavePoint();
    player.setLocation(spot[0], spot[1] - 20);
    tick(world, 1);
    SavePoint savePoint = savePointBy(player);
    assertFalse(savePoint.isLit(), "mossy at first");

    // Another player lights it on their computer: it is gilded here too.
    double[] respawn = savePoint.getRespawnPoint();
    String theirs = "0.0-0.0,rest,40,PLAYER,level-0-0,respawn-" + respawn[0] + ":" + respawn[1]
        + ",lit-" + respawn[0] + ":" + respawn[1];
    world.synchronize(new WorldState(Map.of("you", theirs)));
    world.tick();
    assertTrue(savePoint.isGilding());

    // This player lights it too, then lights another: it stays lit, as they lit both.
    press(world, "+f", "-f");
    world.tick();
    assertArrayEquals(respawn, player.getRespawnPoint());
    player.lightSavePoint(new WorldSpot(respawn[0] + 50 * Ground.BLOCK_PX, respawn[1]));
    world.synchronize(new WorldState(Map.of(
        "you", "0.0-0.0,rest,40,PLAYER,level-0-0,respawn-1.0:2.0,lit-1.0:2.0")));
    world.tick();
    assertTrue(savePoint.isLit(), "still lit by this player, who respawns elsewhere");
    assertEquals(2, player.getLitSavePoints().size());
  }

  @Test
  void savePointLitOnlyByAnotherPlayerGoesOutAsTheyForgetIt() {
    Player player = world.getLocalPlayer();
    double[] spot = nearestSavePoint();
    player.setLocation(spot[0], spot[1] - 20);
    tick(world, 1);
    SavePoint savePoint = savePointBy(player);
    double[] respawn = savePoint.getRespawnPoint();
    world.synchronize(new WorldState(Map.of("you",
        "0.0-0.0,rest,40,PLAYER,level-0-0,lit-" + respawn[0] + ":" + respawn[1])));
    world.tick();
    assertTrue(savePoint.isLit());
    world.synchronize(new WorldState(Map.of("you", "0.0-0.0,rest,40,PLAYER,level-0-0")));
    world.tick();
    assertFalse(savePoint.isLit(), "put out");
  }

  @Test
  void theSavePointsEachPlayerLitReachTheOtherPlayers() {
    Player player = world.getLocalPlayer();
    player.lightSavePoint(new WorldSpot(-12.5, 300.25));
    player.lightSavePoint(new WorldSpot(640, -64));
    World other = new World(new TestStorage(), new TextureFactory());
    other.initialize(new InitializeGameData(false, null, 42L, "you"));
    other.synchronize(new WorldState(Map.of("me", stateOf(world))));
    assertEquals(List.of(new WorldSpot(-12.5, 300.25), new WorldSpot(640, -64)),
        findPlayer(other, "me").getLitSavePoints());
    assertArrayEquals(new double[] {640, -64}, findPlayer(other, "me").getRespawnPoint());
  }

  @Test
  void usingALitSavePointAgainOffersToTravelFromIt() {
    Player player = world.getLocalPlayer();
    double[] spot = nearestSavePoint();
    player.setLocation(spot[0], spot[1] - 20);
    tick(world, 1);
    press(world, "+f", "-f");
    tick(world, 1);
    assertNull(world.takeTravelOffer(), "lit at first, not offered");
    WorldSpot here = savePointBy(player).getRespawnSpot();
    WorldSpot far = new WorldSpot(here.x() + 50 * Ground.BLOCK_PX, here.y());
    world.synchronize(new WorldState(Map.of("you",
        "0.0-0.0,rest,40,PLAYER,level-0-0,respawn-" + here.x() + ":" + here.y()
            + ",lit-" + far.x() + ":" + far.y())));
    world.tick(); // The other player stays while no state of the local one is read back.

    press(world, "+f", "-f");
    world.tick();
    TravelOffer offer = world.takeTravelOffer();
    assertNotNull(offer);
    assertNull(world.takeTravelOffer(), "offered once");
    MapObject.SavePointObject from = offer.from();
    assertEquals(here.x(), from.arrivalX());
    assertEquals(here.y(), from.arrivalY());
    assertTrue(from.lit());
    assertEquals(List.of("You", "you"), from.respawning());
    MapObject east = offer.atlas().next(from, 1, 0);
    assertTrue(east instanceof MapObject.SavePointObject && east.x() > from.x(),
        "the next save point east, generated for the map");
    offer.atlas().close();

    world.handlePlayerCommand(new TravelCommand(far.x(), far.y()));
    assertArrayEquals(new double[] {far.x(), far.y()}, player.getLocation());
    assertArrayEquals(new double[] {far.x(), far.y()}, player.getRespawnPoint(),
        "travelling there makes it where they respawn");
    assertTrue(player.hasLit(far));
  }

  @Test
  void theMapOpensAroundTheLocalPlayer() {
    Player player = world.getLocalPlayer();
    player.setLocation(320, -640);
    WorldAtlas atlas = world.openAtlas();
    assertArrayEquals(new double[] {320, -640}, atlas.home());
    MapFrame frame = new MapFrame(320, -640, 400, 300);
    MapObject you = atlas.objectAt(frame, 200, 150);
    assertTrue(you instanceof MapObject.PlayerObject player2 && player2.local(), "you, mid-map");
    atlas.close();
  }

  @Test
  void travellingToASavePointNoOneLitDoesNothing() {
    Player player = world.getLocalPlayer();
    double[] before = player.getLocation().clone();
    world.handlePlayerCommand(new TravelCommand(640, 640));
    assertArrayEquals(before, player.getLocation());
    assertArrayEquals(new double[] {0, 0}, player.getRespawnPoint());
  }

  @Test
  void theHudShowsTheMinimapTheLocalPlayersHpAndExperienceButNoBarsOverThem() {
    RenderableData frame = world.getSnapshot();
    List<RenderableItem> onScreen = frame.layers().stream()
        .filter(RenderableData.Layer::screenFixed)
        .flatMap(layer -> layer.items().stream())
        .toList();
    assertTrue(onScreen.stream().anyMatch(item -> item.x() == 8 && item.y() == 8
        && item.texture().getWidth() == item.texture().getHeight()), "the minimap");
    int hotbarTop = GameSettings.FRAME_HEIGHT - 42 - 4;
    assertTrue(onScreen.stream().anyMatch(item -> item.texture().getWidth() == 362
        && item.y() + item.texture().getHeight() == hotbarTop - 3), "experience on the hotbar");
    assertTrue(onScreen.stream().anyMatch(item -> item.y() == 8 && item.x() > 8 + 164),
        "hp right of the minimap");

    Player player = world.getLocalPlayer();
    double[] feet = player.getLocation();
    double overHead = feet[1] + player.getHeight();
    assertTrue(frame.layers().stream().filter(layer -> !layer.screenFixed())
        .flatMap(layer -> layer.items().stream())
        .noneMatch(item -> item.y() > overHead && item.y() < overHead + 40
            && item.x() == Math.round(feet[0]) && item.texture().getHeight() <= 12),
        "no bars over their own head");
  }

  @Test
  void whereEachPlayerRespawnsReachesTheOtherPlayers() {
    Player player = world.getLocalPlayer();
    player.setRespawnPoint(-12.5, 300.25);
    String mine = (String) world.getLocalState().getState().values().iterator().next();
    World other = new World(new TestStorage(), new TextureFactory());
    other.initialize(new InitializeGameData(false, null, 42L, "you"));
    other.synchronize(new WorldState(Map.of("me", mine)));
    assertArrayEquals(new double[] {-12.5, 300.25}, findPlayer(other, "me").getRespawnPoint());
  }

  @Test
  void interactingFarFromEverySavePointDoesNothing() {
    Player player = world.getLocalPlayer();
    double[] savePoint = nearestSavePoint();
    player.setLocation(savePoint[0] + 4 * Ground.BLOCK_PX, savePoint[1]);
    tick(world, 1);
    press(world, "+f", "-f");
    tick(world, 60);
    assertArrayEquals(new double[] {0, 0}, player.getRespawnPoint());
  }

  @Test
  void theTkeyShowsAndHidesTheGameInformationOncePerPress() {
    assertTrue(inTopLeftCorner(world).isEmpty(), "hidden at first");
    press(world, "+t");
    assertEquals(1, inTopLeftCorner(world).size());
    press(world, "+t"); // Held: the key repeats.
    assertEquals(1, inTopLeftCorner(world).size());
    press(world, "-t", "+t", "-t");
    assertTrue(inTopLeftCorner(world).isEmpty());
  }

  @Test
  void gooOtherComputersPutDownSlowsThePlayer() {
    Player player = world.getLocalPlayer();
    double[] feet = player.getLocation().clone();
    // Its feet in the middle of the puddle.
    player.setLocation(feet[0], feet[1]);
    WorldState told = new WorldState();
    told.addCommands(List.of(new PlaceCommand(FixtureType.GOO, feet[0], feet[1])));
    world.synchronize(told);
    world.tick();
    world.tick();
    assertEquals(1 - GameSettings.GOO_SLOWDOWN, player.getStatusSpeedCoefficient(), 1e-9);
    for (int i = 0; i < GameSettings.GOO_TICKS; i++) {
      world.tick();
    }
    assertEquals(1, player.getStatusSpeedCoefficient(), 1e-9, "dried up");
  }

  @Test
  void playerRunningPastCreeperIsCaughtInItsGoo() {
    Player player = world.getLocalPlayer();
    double[] feet = player.getLocation().clone();
    Entity creeper = EntityType.CREEPER.create("creeper", new TextureFactory());
    creeper.loadTexture();
    creeper.setLocation(feet[0] + GameSettings.CREEPER_BURST_REACH - 10, feet[1]);
    entitiesOf(world).addEntity(creeper);
    press(world, "+d", "+shift");
    tick(world, 1);
    assertEquals("burst", creeper.getStateMachine().getAnimationName());
    tick(world, 1);
    assertTrue(player.getStatusSpeedCoefficient() < 1, "slowed the tick after");
  }

  @Test
  void theCooldownOfTheWeaponInHandReachesTheOtherPlayers() {
    Player player = world.getLocalPlayer();
    assertEquals(0, player.getCooldownLeft());
    press(world, "+j", "-j");
    world.tick();
    double left = player.getCooldownLeft();
    assertTrue(left > 0.9 && left <= 1, "just started: " + left);

    String mine = (String) world.getLocalState().getState().values().iterator().next();
    World other = new World(new TestStorage(), new TextureFactory());
    other.initialize(new InitializeGameData(false, null, 42L, "you"));
    other.synchronize(new WorldState(Map.of("me", mine)));
    assertEquals(left, findPlayer(other, "me").getCooldownLeft(), 0.01);

    for (int i = 0; i < 600 && player.getCooldownLeft() > 0; i++) {
      world.tick();
    }
    assertEquals(0, player.getCooldownLeft());
    assertFalse(((String) world.getLocalState().getState().values().iterator().next())
        .contains("cooldown"), "not sent once it is ready");
  }

  @Test
  void theChargeOfTheWeaponInHandReachesTheOtherPlayers() {
    Player player = world.getLocalPlayer();
    player.takeUp(WeaponKind.RANGED,
        player.getArsenal().getRack(WeaponKind.RANGED).getWeapons().indexOf("staff"));
    assertEquals(0, player.getChargeProgress());
    press(world, "+j");
    for (int i = 0; i < GameSettings.STAFF_CHARGE_TICKS / 2; i++) {
      world.tick();
    }
    double charge = player.getChargeProgress();
    assertTrue(charge > 0.4 && charge < 0.6, "half charged: " + charge);

    World other = new World(new TestStorage(), new TextureFactory());
    other.initialize(new InitializeGameData(false, null, 42L, "you"));
    other.synchronize(new WorldState(Map.of("me", stateOf(world))));
    assertEquals(charge, findPlayer(other, "me").getChargeProgress(), 0.01);

    for (int i = 0; i < GameSettings.STAFF_CHARGE_TICKS + 30; i++) {
      world.tick();
    }
    assertEquals(1, player.getChargeProgress(), "full, and it stays full");
    other.synchronize(new WorldState(Map.of("me", stateOf(world))));
    assertEquals(1, findPlayer(other, "me").getChargeProgress());

    press(world, "-j");
    tick(world, 2);
    assertEquals(0, player.getChargeProgress());
    assertFalse(stateOf(world).contains("charge"), "not sent once let go of");
    other.synchronize(new WorldState(Map.of("me", stateOf(world))));
    assertEquals(0, findPlayer(other, "me").getChargeProgress());
  }

  private static String stateOf(World world) {
    return (String) world.getLocalState().getState().values().iterator().next();
  }

  private static Player findPlayer(World world, String id) {
    return (Player) entitiesOf(world).getEntity(id);
  }

  private static Entities entitiesOf(World world) {
    try {
      var entities = World.class.getDeclaredMethod("entities");
      entities.setAccessible(true);
      return (Entities) entities.invoke(world);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }
}
