package game.interactor.gameModel.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.interactor.gameModel.weather.Weather;
import game.interactor.gameModel.weather.WeatherSound;
import game.interactor.outputData.RenderableData.Layer;
import game.interactor.gameModel.core.GameSettings;
import java.util.List;
import org.junit.jupiter.api.Test;

class FilterTest {

  private static final double NOON = 0.5;
  private static final double MIDNIGHT = 0;

  /** A filter whose lightning only comes when a test strikes on purpose. */
  private static FilterScene filter() {
    FilterScene filter = new FilterScene(1);
    filter.weatherLayer().setStrikeReady(false);
    return filter;
  }

  private static void run(FilterScene filter, double seconds) {
    for (int i = 0; i < seconds * GameSettings.FPS; i++) {
      filter.tick(null);
      filter.layer(0, 0, List.of());
    }
  }

  @Test
  void eachTickMovesTheDayOnAndADayLastsTenMinutes() {
    FilterScene filter = filter();
    double start = filter.clock().timeOfDay();
    filter.tick(null);
    assertEquals(1.0 / filter.clock().ticksPerDay(), filter.clock().timeOfDay() - start, 1e-12);
    assertEquals(
        Math.round(FilterScene.DAY_SECONDS * GameSettings.FPS), filter.clock().ticksPerDay());
  }

  @Test
  void aClearMiddayHasNothingToLayOverTheView() {
    FilterScene filter = filter();
    filter.clock().setTimeOfDay(NOON);
    Layer layer = filter.layer(0, 0, List.of());
    assertTrue(layer.screenFixed());
    assertTrue(layer.items().isEmpty());
    assertEquals(1, filter.sun().daylight(), 1e-9);
  }

  @Test
  void nightTintsTheWholeViewAndReusesItsImage() {
    FilterScene filter = filter();
    filter.clock().setTimeOfDay(MIDNIGHT);
    Layer first = filter.layer(0, 0, List.of());
    assertEquals(1, first.items().size());
    assertEquals(0, first.items().get(0).x());
    assertEquals(0, first.items().get(0).y());
    assertEquals(FilterScene.DEFAULT_VIEW_WIDTH, first.items().get(0).texture().getWidth());
    Layer again = filter.layer(10, 20, List.of());
    assertSame(first.items().get(0).texture(), again.items().get(0).texture(), "same colour");
    filter.clock().setTimeOfDay(0.27);
    Layer dawn = filter.layer(0, 0, List.of());
    assertNotSame(first.items().get(0).texture(), dawn.items().get(0).texture(), "new colour");
  }

  @Test
  void rainIsLaidOverTheViewAndHeard() {
    FilterScene filter = filter();
    filter.clock().setTimeOfDay(NOON);
    filter.setWeather(Weather.RAIN);
    run(filter, 3);
    Layer layer = filter.layer(0, 0, List.of());
    assertEquals(1, layer.items().size(), "no tint at noon, just the weather");
    assertEquals(Weather.RAIN, filter.getWeather());
    assertEquals(WeatherSound.LIGHT_RAIN, filter.loopingSounds().get(0).name());
    assertEquals(Weather.RAIN.cloudCover(), filter.cloudCover(), 1e-9);
  }

  @Test
  void lightningIsFollowedByThunder() {
    FilterScene filter = filter();
    filter.setWeather(Weather.THUNDERSTORM);
    run(filter, 1);
    filter.weatherLayer().strikeLightning();
    run(filter, 4.2);
    // The thunder was heard at most 4 seconds after the flash, and has since left the frames.
    assertTrue(filter.soundEvents().isEmpty());
    filter.weatherLayer().strikeLightning();
    boolean heard = false;
    for (int i = 0; i < 4.2 * GameSettings.FPS && !heard; i++) {
      filter.tick(null);
      heard = !filter.soundEvents().isEmpty();
    }
    assertTrue(heard, "thunder after the flash");
  }

  @Test
  void aNewViewSizeKeepsTheWeather() {
    FilterScene filter = filter();
    filter.setWeather(Weather.SNOW);
    filter.setViewSize(1280, 720);
    filter.clock().setTimeOfDay(MIDNIGHT);
    run(filter, 2);
    Layer layer = filter.layer(0, 0, List.of());
    assertEquals(2, layer.items().size(), "the night's tint and the snow");
    for (var item : layer.items()) {
      assertEquals(1280, item.texture().getWidth());
      assertEquals(720, item.texture().getHeight());
    }
    assertEquals(Weather.SNOW, filter.getWeather());
    assertEquals(Weather.SNOW, filter.weatherLayer().getWeather());
  }

  @Test
  void weatherAskedForFromAnotherThreadArrivesWhenRequestsAreCarriedOut() throws Exception {
    FilterScene filter = new FilterScene(1);
    Thread service = new Thread(() -> filter.requestWeather(Weather.FOG));
    service.start();
    service.join();
    assertEquals(Weather.CLEAR, filter.getWeather(), "not before");
    assertTrue(filter.hasRequests());
    filter.applyRequests();
    assertFalse(filter.hasRequests());
    assertEquals(Weather.FOG, filter.getWeather());
  }

  @Test
  void aTimeOfDayAskedForIsSetWhenRequestsAreCarriedOutAndOnlyThen() {
    FilterScene filter = new FilterScene(1);
    double before = filter.clock().timeOfDay();
    filter.requestTimeOfDay(NOON);
    assertEquals(before, filter.clock().timeOfDay(), "not before");
    filter.applyRequests();
    assertEquals(NOON, filter.clock().timeOfDay(), 1e-3);
    assertFalse(filter.hasRequests());
  }

  @Test
  void theLatestWeatherAskedForWins() {
    FilterScene filter = new FilterScene(1);
    filter.requestWeather(Weather.RAIN);
    filter.requestWeather(Weather.SNOW);
    filter.applyRequests();
    assertEquals(Weather.SNOW, filter.getWeather());
  }

  @Test
  void cloudyWeatherGreysTheTerrain() {
    FilterScene filter = filter();
    filter.clock().setTimeOfDay(NOON);
    assertEquals(1, filter.terrainLight().saturation());
    filter.setWeather(Weather.CLOUDY);
    run(filter, 10);
    assertEquals(Weather.CLOUDY.saturation(), filter.terrainLight().saturation(), 1e-9);
  }

  @Test
  void theNextStrikeIsHeldUntilTheTerrainLitByItIsReady() {
    FilterScene filter = new FilterScene(1);
    filter.setWeather(Weather.THUNDERSTORM);
    filter.setStrikeReady(false);
    filter.weatherLayer().strikeLightningSoon();
    run(filter, 1);
    assertFalse(filter.isStrikeBright(), "held");
    assertEquals(0, filter.secondsUntilStrike(), "due");
    filter.setStrikeReady(true);
    boolean bright = false;
    for (int i = 0; i < GameSettings.FPS && !bright; i++) {
      filter.tick(null);
      filter.layer(0, 0, List.of());
      bright = filter.isStrikeBright();
    }
    assertTrue(bright, "goes ahead once ready");
  }
}
