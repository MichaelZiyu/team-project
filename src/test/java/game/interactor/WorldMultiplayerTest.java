package game.interactor;

import game.interactor.gameModel.weather.Ground;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.gameModel.weather.Weather;
import game.interactor.inputData.WorldState;
import game.interactor.outputData.RenderableData.RenderableItem;
import game.settings.GameSettings;
import java.util.List;
import java.util.Map;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.Test;

class WorldMultiplayerTest {

  private static World newWorld() {
    World world = new World(new GameStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
    return world;
  }

  /** The players drawn in a frame, told apart by the size of their pictures. */
  private static List<RenderableItem> players(World world) {
    return world.getSnapshot().layers().stream()
        .filter(layer -> !layer.screenFixed())
        .flatMap(layer -> layer.items().stream())
        .filter(item -> item.texture().getWidth() == GameSettings.PLAYER_WIDTH
            && item.texture().getHeight() == GameSettings.PLAYER_HEIGHT)
        .toList();
  }

  @Test
  void anotherPlayerAppearsWhereTheirComputerSaysAndLeavesWhenTheyGo() {
    World world = newWorld();
    int alone = players(world).size();

    world.synchronize(new WorldState(Map.of("p2", "100.0-250.0,moveleft")));
    world.tick();
    assertEquals(alone + 1, players(world).size());
    // Drawn on the terrace under where their computer says they are.
    int lift = world.getMap().ground().heightAt(Ground.tileAt(100), Ground.tileAt(250))
        * Ground.STEP_PX;
    assertTrue(
        players(world).stream().anyMatch(item -> item.x() == 100 && item.y() == 250 + lift));

    world.synchronize(new WorldState(Map.of()));
    assertEquals(alone, players(world).size());
  }

  @Test
  void aStateThatCannotBeReadIsSkipped() {
    World world = newWorld();
    int alone = players(world).size();
    world.synchronize(new WorldState(Map.of("p2", "not a state")));
    assertEquals(alone, players(world).size());
  }

  @Test
  void theLocalStateIsThePlayersPositionAndAnimation() {
    World world = newWorld();
    Map<String, Object> state = world.getLocalState().getState();
    assertEquals(1, state.size());
    WorldState.EntityState mine = WorldState.parse((String) state.values().iterator().next());
    assertEquals("rest", mine.animation());
  }

  @Test
  void theSkyIsTheTimeOfDayAndTheWeatherAndCanBeFollowed() {
    World host = newWorld();
    World visitor = newWorld();
    host.applySky("0.75,RAIN");
    assertTrue(host.getSky().startsWith("0.75,RAIN,"), host.getSky());

    visitor.applySky(host.getSky());
    visitor.tick();

    assertEquals("RAIN", visitor.getSky().split(",")[1]);
    assertEquals(0.75, Double.parseDouble(visitor.getSky().split(",")[0]), 0.01);
  }

  @Test
  void aSkyThatCannotBeReadChangesNothing() {
    World world = newWorld();
    String before = world.getSky();
    world.applySky("teatime");
    world.applySky(null);
    assertEquals(before, world.getSky());
  }

  @Test
  void theSeedIsTheWorlds() {
    assertEquals(42L, newWorld().getSeed());
  }
}
