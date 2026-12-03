package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

  /** The width of the tint laid over the view, at midnight when there always is one. */
  private static int tintWidthAtMidnight(World world) {
    world.applySky("0.0,CLEAR");
    return world.getSnapshot().layers().stream()
        .filter(layer -> layer.screenFixed() && !layer.items().isEmpty())
        .findFirst()
        .orElseThrow()
        .items()
        .get(0)
        .texture()
        .getWidth();
  }

  @Test
  void theTintCoversTheWholeViewOfANewOrLoadedWorld() throws Exception {
    int width = GameSettings.FRAME_WIDTH;
    int height = GameSettings.FRAME_HEIGHT;
    try {
      GameSettings.FRAME_WIDTH = 1728;
      GameSettings.FRAME_HEIGHT = 1117;
      World played = new World(new GameStorage(), new TextureFactory());
      played.initialize(new InitializeGameData(false, null, 42L, "p"));
      assertEquals(1728, tintWidthAtMidnight(played), "a new world");

      java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
      try (java.io.ObjectOutputStream out = new java.io.ObjectOutputStream(bytes)) {
        out.writeObject(played);
      }
      World saved;
      try (java.io.ObjectInputStream in = new java.io.ObjectInputStream(
          new java.io.ByteArrayInputStream(bytes.toByteArray()))) {
        saved = (World) in.readObject();
      }
      World loaded = new World(new GameStorage() {
        @Override
        public World loadGame(String filename) {
          return saved;
        }
      }, new TextureFactory());
      loaded.initialize(new InitializeGameData(true, "test", 0L, null));
      assertEquals(1728, tintWidthAtMidnight(loaded), "a loaded world");
    } finally {
      GameSettings.FRAME_WIDTH = width;
      GameSettings.FRAME_HEIGHT = height;
    }
  }
}
