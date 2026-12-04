package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.gameModel.weather.WeatherLayer.LightningState;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.Test;

class WorldLightningSyncTest {

  private static World newWorld() {
    World world = new World(new GameStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
    return world;
  }

  private static LightningState lightning(World world) {
    return world.getFilter().lightningState();
  }

  @Test
  void theSkyCarriesTheHostsLightning() {
    World host = newWorld();
    host.applySky("0.5,THUNDERSTORM");
    String[] parts = host.getSky().split(",");
    assertEquals(6, parts.length);
    LightningState state = lightning(host);
    assertEquals(String.valueOf(state.strikes()), parts[2]);
    assertEquals(String.valueOf(state.strikeSeed()), parts[4]);
    assertEquals(String.valueOf(state.upcomingSeed()), parts[5]);
  }

  @Test
  void aVisitorStrikesWhenTheHostDoesWithTheHostsFlash() throws Exception {
    World host = newWorld();
    World visitor = newWorld();
    host.applySky("0.5,THUNDERSTORM");
    visitor.applySky(host.getSky());
    int before = lightning(visitor).strikes();

    host.getFilter().weatherLayer().strikeLightning();
    visitor.applySky(host.getSky());
    long deadline = System.nanoTime() + 5_000_000_000L;
    while (lightning(visitor).strikes() == before && System.nanoTime() < deadline) {
      visitor.tick();
      Thread.sleep(16);
    }
    assertEquals(before + 1, lightning(visitor).strikes());
    assertEquals(lightning(host).strikeSeed(), lightning(visitor).strikeSeed());
    assertEquals(lightning(host).upcomingSeed(), lightning(visitor).upcomingSeed());
  }

  @Test
  void aSkyOfOnlyTimeAndWeatherStillApplies() {
    World world = newWorld();
    world.applySky("0.25,SNOW");
    assertTrue(world.getSky().startsWith("0.25,SNOW,"));
  }

  @Test
  void unreadableLightningStillAppliesTimeAndWeather() {
    World world = newWorld();
    LightningState before = lightning(world);
    world.applySky("0.25,RAIN,x,y,z,w");
    assertTrue(world.getSky().startsWith("0.25,RAIN,"));
    assertEquals(before, lightning(world));
  }

  @Test
  void noStormReadsBackAsNeverStriking() {
    World host = newWorld();
    host.applySky("0.5,CLEAR");
    World visitor = newWorld();
    visitor.applySky(host.getSky());
    assertEquals(Double.POSITIVE_INFINITY, lightning(visitor).secondsUntilStrike());
  }
}
