package game.interactor.gameModel.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.outputData.RenderableData.Layer;
import java.util.List;
import org.junit.jupiter.api.Test;

class GameMapTest {

  private final FilterScene filter = new FilterScene(1);
  private final GameMapScene map =
      new GameMapScene(42L, new TextureFactory(), filter::terrainLight, 800, 600);

  /** Asks for the map's layer until its first chunks have been painted in the background. */
  private Layer paintedLayer() throws InterruptedException {
    for (int i = 0; i < 200; i++) {
      List<Layer> layers = map.getRenderableLayers(0, 0, List.of());
      assertEquals(1, layers.size());
      if (!layers.get(0).items().isEmpty()) {
        return layers.get(0);
      }
      Thread.sleep(50);
    }
    throw new AssertionError("no terrain painted within ten seconds");
  }

  @Test
  void theMapDrawsTheTerrainAroundTheCameraFixedToTheWorld() throws InterruptedException {
    Layer layer = paintedLayer();
    assertFalse(layer.screenFixed());
    assertTrue(layer.items().stream().allMatch(item -> item.texture().getImage() != null));
  }

  @Test
  void theWeatherLandsOnTheTerrainsOwnHeights() {
    for (int x = -20; x < 20; x += 3) {
      for (int y = -20; y < 20; y += 3) {
        assertEquals(map.terrain().heightAt(x, y), map.ground().heightAt(x, y));
      }
    }
  }

  @Test
  void theFilterLightsTheTerrainByTheSunAndDimsItUnderCloud() {
    double clear = filter.terrainLight().sunlight();
    filter.setWeather(game.interactor.gameModel.weather.Weather.THUNDERSTORM);
    for (int i = 0; i < 600; i++) {
      filter.tick(null);
    }
    assertTrue(filter.terrainLight().sunlight() < clear, "dimmer under the storm's clouds");
  }
}
