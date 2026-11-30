
package game.gameOutput;

import common.InputBuffer;
import game.controller.GameController;
import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.World;
import game.interactor.outputData.RenderableData;
import game.settings.GameSettings;
import menu.GameAudio;
import menu.GamePanel;
import menu.GameView;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class PlayerRenderingIntegrationTest {

    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;

    /**
     * Initializes a real game world and verifies that the
     * resting player is rendered at the camera position.
     *
     * The window displays the actual resting animation
     * for approximately eight seconds.
     */
    @Test
    void initializedPlayerPlaysRestAnimation() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());

        World world = new World(
                new GameStorage(),
                new TextureFactory()
        );

        JFrame window = new JFrame("Player Integration Test");
        GamePanel panel = new GamePanel();
        GameAudio audio = new GameAudio();

        GameRenderer renderer = new GameRenderer(
                new GameView(panel, audio),
                WIDTH,
                HEIGHT
        );

        GameController controller = new GameController(
                world,
                renderer,
                new InputBuffer()
        );

        try {
            controller.initializeGame(
                    new InitializeGameData(
                            false,
                            "integration-test",
                            42L,
                            "test-player"
                    )
            );

            SwingUtilities.invokeAndWait(() -> {
                panel.setPreferredSize(
                        new Dimension(WIDTH, HEIGHT)
                );

                window.setContentPane(panel);
                window.setDefaultCloseOperation(
                        JFrame.DISPOSE_ON_CLOSE
                );

                window.pack();
                window.setLocationRelativeTo(null);
                window.setVisible(true);
            });

            BufferedImage[] expectedFrames = {
                    readImage("000-180.png"),
                    readImage("001-8.png"),
                    readImage("002-15.png"),
                    readImage("003-8.png")
            };

            for (int tick = 0;
                 tick < GameSettings.FPS * 8;
                 tick++) {

                RenderableData snapshot = world.getSnapshot();

                assertNotNull(snapshot);

                // Verify the actual renderer's coordinate conversion.
                List<GameViewBoundary.ScreenItem> items =
                        GameRenderer.toScreen(
                                snapshot, WIDTH, HEIGHT
                        );

                assertEquals(1, items.size());

                GameViewBoundary.ScreenItem player = items.getFirst();

                // Player's bottom centre must equal screen centre.
                assertEquals(
                        WIDTH / 2,
                        player.x() + player.width() / 2
                );

                assertEquals(
                        HEIGHT / 2,
                        player.y() + player.height()
                );

                // Verify the exact image expected at this game tick.
                assertImageEquals(
                        expectedFrames[expectedFrame(tick)],
                        player.texture().getImage()
                );

                renderer.submitSnapshot(snapshot);
                renderer.renderFrame();

                // Wait for the renderer's queued Swing update.
                SwingUtilities.invokeAndWait(() -> {});

                world.tick();

                Thread.sleep(1000L / GameSettings.FPS);
            }
        } finally {
            SwingUtilities.invokeAndWait(window::dispose);
            audio.close();
        }
    }

    private int expectedFrame(int tick) {
        int progress = tick % 211;

        if (progress < 180) return 0;
        if (progress < 188) return 1;
        if (progress < 203) return 2;

        return 3;
    }

    private BufferedImage readImage(String filename)
            throws Exception {

        return ImageIO.read(
                getClass().getResource(
                        "/textures/player/rest/" + filename
                )
        );
    }

    private void assertImageEquals(
            BufferedImage expected,
            BufferedImage actual
    ) {
        assertNotNull(actual);
        assertEquals(expected.getWidth(), actual.getWidth());
        assertEquals(expected.getHeight(), actual.getHeight());

        int width = expected.getWidth();
        int height = expected.getHeight();

        assertArrayEquals(
                expected.getRGB(
                        0, 0, width, height, null, 0, width
                ),
                actual.getRGB(
                        0, 0, width, height, null, 0, width
                )
        );
    }
}
