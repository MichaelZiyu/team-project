package menu;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import game.gameOutput.GameViewBoundary.ScreenItem;
import game.interactor.gameModel.core.Texture;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.Test;

class GamePanelTest {

  private static final int WIDTH = 80;
  private static final int HEIGHT = 60;

  private static ScreenItem square(Color colour, int x, int y) {
    BufferedImage image = new BufferedImage(40, 40, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = image.createGraphics();
    graphics.setColor(colour);
    graphics.fillRect(0, 0, 40, 40);
    graphics.dispose();
    return new ScreenItem(new Texture(image, 40, 40), x, y, 40, 40);
  }

  /** Shows frames one after another, and returns what the panel looks like after the last. */
  private static int[] shown(boolean prepared, List<List<ScreenItem>> frames) {
    GamePanel panel = new GamePanel();
    panel.setSize(WIDTH, HEIGHT);
    BufferedImage screen = new BufferedImage(2 * WIDTH, 2 * HEIGHT, BufferedImage.TYPE_INT_RGB);
    for (List<ScreenItem> frame : frames) {
      if (prepared) {
        panel.prepare(frame);
      }
      panel.setFrame(frame);
      Graphics2D graphics = screen.createGraphics();
      graphics.scale(2, 2);
      panel.paint(graphics);
      graphics.dispose();
    }
    return screen.getRGB(0, 0, 2 * WIDTH, 2 * HEIGHT, null, 0, 2 * WIDTH);
  }

  @Test
  void aFramePutTogetherFirstLooksTheSameAsOneDrawnImageByImage() {
    List<ScreenItem> first = List.of(square(Color.RED, 0, 0));
    List<ScreenItem> second =
        List.of(square(Color.BLUE, 10, 5), square(new Color(0, 255, 0, 255), 30, 25));
    List<List<ScreenItem>> frames = List.of(first, second, first, second);
    assertArrayEquals(shown(false, frames), shown(true, frames));
  }
}
