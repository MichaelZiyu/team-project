package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.TestStorage;
import game.data.TextureFactory;
import game.interactor.gameModel.weather.Ground;
import game.interactor.gameModel.Skin;
import game.interactor.inputData.PlayerCommand;
import game.interactor.inputData.SkinCommand;
import game.interactor.inputData.WorldState;
import game.interactor.outputData.RenderableData;
import common.InitializeGameData;
import org.junit.jupiter.api.Test;

class WorldJumpTest {

  private static World newWorld() {
    World world = new World(new TestStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
    world.tick();
    return world;
  }

  private static void ticks(World world, int count) {
    for (int i = 0; i < count; i++) {
      world.tick();
    }
  }

  @Test
  void spaceHopsAndLands() {
    World world = newWorld();
    double standing = world.getPlayerElevation();
    world.handlePlayerCommand(PlayerCommand.getCommand("+space"));
    ticks(world, 10);
    assertTrue(world.getPlayerElevation() > standing + 30, "in the air");
    ticks(world, 30);
    assertEquals(standing, world.getPlayerElevation());
  }

  @Test
  void othersAreToldHowHighAJumpingPlayerIsAndNothingOnceItLands() {
    World world = newWorld();
    world.handlePlayerCommand(PlayerCommand.getCommand("+space"));
    ticks(world, 10);
    WorldState.EntityState jumping =
        WorldState.parse((String) world.getLocalState().getState().get("me"));
    assertEquals(world.getPlayerElevation(), jumping.elevation());
    ticks(world, 30);
    WorldState.EntityState landed =
        WorldState.parse((String) world.getLocalState().getState().get("me"));
    assertEquals(null, landed.elevation());
  }

  @Test
  void theCameraStaysAtTheGroundWhileThePlayerJumpsSoThatTheJumpIsSeen() {
    World world = newWorld();
    ticks(world, 1);
    double standing = world.getPlayerElevation();
    world.handlePlayerCommand(PlayerCommand.getCommand("+space"));
    ticks(world, 10);
    assertTrue(world.getPlayerElevation() > standing + 30, "in the air");
    RenderableData frame = world.getSnapshot();
    double[] feet = world.getPlayerLocation();
    assertEquals(feet[1] + standing, frame.cameraY(), 1e-9);
  }

  @Test
  void aLoadedWorldStandsOnItsGround() {
    World world = newWorld();
    Ground ground = world.getMap().ground();
    int[] high = highTileNearStart(ground);
    double[] feet = world.getPlayerLocation();
    feet[0] = high[0] * Ground.BLOCK_PX + Ground.BLOCK_PX / 2.0;
    feet[1] = high[1] * Ground.BLOCK_PX + Ground.BLOCK_PX / 2.0;
    world.tick();
    double standing = world.getPlayerElevation();
    assertTrue(standing >= Ground.STEP_PX, "on a terrace");
    World loaded = new TestStorage().saveAndLoad("jump", world);
    loaded.tick();
    assertEquals(standing, loaded.getPlayerElevation());
  }

  /** Finds a tile at least one level up, near where a new player starts. */
  private static int[] highTileNearStart(Ground ground) {
    for (int radius = 0; radius < 200; radius++) {
      for (int x = -radius; x <= radius; x++) {
        for (int y = -radius; y <= radius; y++) {
          if (ground.heightAt(x, y) >= 1) {
            return new int[] {x, y};
          }
        }
      }
    }
    throw new IllegalStateException("no terrace near the start");
  }

  private static String animation(World world) {
    return WorldState.parse((String) world.getLocalState().getState().get("me")).animation();
  }

  @Test
  void aSkinWithAJumpShowsItInTheAirAndOthersSeeItsSkin() {
    World world = newWorld();
    world.handlePlayerCommand(new SkinCommand(Skin.GPT));
    world.tick();
    assertEquals(Skin.GPT, world.getPlayerSkin());
    assertEquals(Skin.GPT, WorldState.parse((String) world.getLocalState().getState().get("me")).skin());
    world.handlePlayerCommand(PlayerCommand.getCommand("+space"));
    ticks(world, 5);
    assertTrue(animation(world).startsWith("jump"), animation(world));
    ticks(world, 40);
    assertFalse(animation(world).startsWith("jump"), "landed");
  }

  @Test
  void theDefaultSkinHasNoJumpAndKeepsStanding() {
    World world = newWorld();
    world.handlePlayerCommand(PlayerCommand.getCommand("+space"));
    ticks(world, 5);
    assertEquals("rest", animation(world));
  }
}
