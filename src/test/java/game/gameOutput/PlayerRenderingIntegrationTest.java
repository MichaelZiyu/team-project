package game.gameOutput;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import game.TestStorage;
import game.data.TextureFactory;
import game.interactor.World;
import game.interactor.gameModel.core.GameSettings;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.imageio.ImageIO;
import common.InitializeGameData;
import org.junit.jupiter.api.Test;

/** Draws a real game world, to check how its player is seen. */
class PlayerRenderingIntegrationTest {

  private static final int WIDTH = 800;
  private static final int HEIGHT = 600;

  /** The resting animation's images; each name ends with how many ticks it is seen for. */
  private static final List<String> REST =
      List.of("000-180.png", "001-8.png", "002-15.png", "003-8.png");

  @Test
  void aNewPlayerRestsInTheMiddleOfTheScreen() throws Exception {
    World world = new World(new TestStorage(), new TextureFactory());
    world.initialize(new InitializeGameData(false, "integration-test", 42L, "test-player"));

    for (String name : REST) {
      int[] expected = pixels(ImageIO.read(
          getClass().getResource("/textures/player/default/rest/" + name)));
      int ticks = Integer.parseInt(name.substring(4, name.indexOf('.')));
      assertArrayEquals(expected, pixels(imageOfPlayer(world)), "first tick of " + name);
      tick(world, ticks - 1);
      assertArrayEquals(expected, pixels(imageOfPlayer(world)), "last tick of " + name);
      tick(world, 1);
    }
  }

  private static void tick(World world, int ticks) {
    for (int i = 0; i < ticks; i++) {
      world.tick();
    }
  }

  /** Finds what is as big as the player and has its feet in the middle of the screen. */
  private static BufferedImage imageOfPlayer(World world) {
    List<GameViewBoundary.ScreenItem> found =
        GameRenderer.toScreen(world.getSnapshot(), WIDTH, HEIGHT).stream()
            .filter(item -> item.width() == GameSettings.PLAYER_WIDTH
                && item.height() == GameSettings.PLAYER_HEIGHT
                && item.x() + item.width() / 2 == WIDTH / 2
                && item.y() + item.height() == HEIGHT / 2)
            .toList();
    assertEquals(1, found.size());
    return found.getFirst().texture().getImage();
  }

  private static int[] pixels(BufferedImage image) {
    return image.getRGB(
        0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
  }
}
