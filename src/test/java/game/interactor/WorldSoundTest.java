package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.gameModel.weather.Weather;
import game.interactor.gameModel.weather.WeatherSound;
import game.interactor.outputData.RenderableData;
import game.settings.GameSettings;
import java.util.List;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.Test;

class WorldSoundTest {

  private static World newWorld() {
    World world = new World(new GameStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
    return world;
  }

  @Test
  void aClearDayIsSilent() {
    assertTrue(newWorld().getSnapshot().loopingSounds().isEmpty());
  }

  @Test
  void theSoundOfRainReachesTheFrame() {
    World world = newWorld();
    world.getFilter().setWeather(Weather.RAIN);
    for (int i = 0; i < 5 * GameSettings.FPS; i++) {
      world.tick();
    }
    RenderableData frame = world.getSnapshot();
    assertFalse(frame.loopingSounds().isEmpty());
    assertEquals(world.getFilter().loopingSounds(), frame.loopingSounds());
  }

  @Test
  void everyWeatherSoundHasItsFile() {
    for (String sound : List.of(WeatherSound.LIGHT_RAIN, WeatherSound.HEAVY_RAIN,
        "weather/thunder-close", "weather/thunder-rumble")) {
      assertNotNull(getClass().getResource("/sounds/" + sound + ".wav"), sound);
    }
  }
}
