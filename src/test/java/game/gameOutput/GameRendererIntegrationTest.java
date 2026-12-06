package game.gameoutput;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import game.interactor.gamemodel.Texture;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.Layer;
import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import menu.GameAudio;
import menu.GamePanel;
import menu.GameView;
import org.junit.jupiter.api.Test;

/**
 * Runs the real renderer, view and panel with a generated texture, without a World or asset files.
 * Run this class in IntelliJ to see the window. It closes after one second or when you close it.
 * Set the VM option -DgameRenderer.previewSeconds=30 for a longer preview.
 */
class GameRendererIntegrationTest {

  private static final int WIDTH = 800;
  private static final int HEIGHT = 600;
  private static final int RECT_WIDTH = 240;
  private static final int RECT_HEIGHT = 80;

  @Test
  void fakeTextureIsRenderedInRealWindow() throws Exception {
    assumeFalse(GraphicsEnvironment.isHeadless(),
        "This test needs a desktop to display its window");

    Texture texture = blueRectangle();
    RenderableData snapshot = new RenderableData(
        0, 0, List.of(Layer.inWorld(List.of(new RenderableItem(texture, 0, 0)))));
    CountDownLatch closed = new CountDownLatch(1);
    JFrame[] window = new JFrame[1];
    GamePanel[] panel = new GamePanel[1];
    GameRenderer[] renderer = new GameRenderer[1];
    GameAudio audio = new GameAudio();

    try {
      SwingUtilities.invokeAndWait(() -> {
        panel[0] = new GamePanel();
        panel[0].setPreferredSize(new Dimension(WIDTH, HEIGHT));
        panel[0].setBackground(Color.WHITE);
        window[0] = new JFrame("GameRenderer integration test - blue rectangle");
        window[0].setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        window[0].addWindowListener(new WindowAdapter() {
          @Override
          public void windowClosed(WindowEvent event) {
            closed.countDown();
          }
        });
        window[0].setContentPane(panel[0]);
        window[0].setResizable(false);
        window[0].pack();
        window[0].setLocationRelativeTo(null);
        window[0].setVisible(true);
        renderer[0] = new GameRenderer(new GameView(panel[0], audio), WIDTH, HEIGHT);
      });

      renderer[0].submitSnapshot(snapshot);
      // Draw one real frame using the normal Swing executor. No perpetual renderer thread is
      // needed for this static preview; the panel retains the frame and repaints when exposed.
      renderer[0].renderFrame();

      // This EDT task runs after the renderer's queued GameView.show call.
      SwingUtilities.invokeAndWait(() -> {
        assertTrue(window[0].isShowing(), "The actual game panel must be in a visible window");
        BufferedImage painted = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = painted.createGraphics();
        try {
          panel[0].paint(graphics);
        } finally {
          graphics.dispose();
        }
        // The world's (0, 0) is the rectangle's bottom centre: screen bounds (280, 220)-(520, 300).
        for (int y = 0; y < HEIGHT; y++) {
          for (int x = 0; x < WIDTH; x++) {
            boolean inside = x >= 280 && x < 520 && y >= 220 && y < 300;
            int expected = (inside ? Color.BLUE : Color.WHITE).getRGB();
            if (painted.getRGB(x, y) != expected) {
              assertEquals(expected, painted.getRGB(x, y), "Incorrect pixel at " + x + ", " + y);
            }
          }
        }
      });

      closed.await(Math.max(0, Long.getLong("gameRenderer.previewSeconds", 1L)), TimeUnit.SECONDS);
    } finally {
      SwingUtilities.invokeAndWait(() -> {
        if (window[0] != null) {
          window[0].dispose();
        }
      });
      audio.close();
    }
  }

  /** Creates a fake asset entirely in memory, wrapped in the production Texture class. */
  private static Texture blueRectangle() {
    BufferedImage image = new BufferedImage(RECT_WIDTH, RECT_HEIGHT, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = image.createGraphics();
    try {
      graphics.setColor(Color.BLUE);
      graphics.fillRect(0, 0, RECT_WIDTH, RECT_HEIGHT);
    } finally {
      graphics.dispose();
    }
    return new Texture(image, RECT_WIDTH, RECT_HEIGHT);
  }
}
