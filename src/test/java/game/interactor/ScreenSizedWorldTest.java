package game.interactor;

import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.outputData.RenderableData;
import game.settings.GameSettings;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.Test;

class ScreenSizedWorldTest {

  @Test
  void aWorldBuiltForAMacScreenDrawsAFrame() {
    int width = GameSettings.FRAME_WIDTH;
    int height = GameSettings.FRAME_HEIGHT;
    try {
      // A 14-inch MacBook Pro's screen, in points: not a size the game was made for.
      GameSettings.FRAME_WIDTH = 1728;
      GameSettings.FRAME_HEIGHT = 1117;
      World world = new World(new GameStorage(), new TextureFactory());
      world.initialize(new InitializeGameData(false, null, 42L, "p"));

      RenderableData frame = null;
      for (int i = 0; i < 60; i++) {
        world.tick();
        frame = world.getSnapshot();
      }

      assertTrue(
          frame.layers().stream()
              .filter(layer -> !layer.screenFixed())
              .anyMatch(layer -> !layer.items().isEmpty()),
          "the terrain is drawn");
    } finally {
      GameSettings.FRAME_WIDTH = width;
      GameSettings.FRAME_HEIGHT = height;
    }
  }
}
