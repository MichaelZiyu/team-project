package game.controller;

import game.TestStorage;
import common.InputBuffer;
import game.data.TextureFactory;
import game.gameOutput.GameRenderer;
import game.interactor.World;
import game.interactor.gameModel.core.GameSettings;
import menu.GameAudio;
import menu.GamePanel;
import menu.GameView;
import common.InitializeGameData;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

public class GameControllerTest {

    @Test
    public void testControllerRunsAndExitsOnRequest() {
        GameControllerBoundary controller =
                TestControllerFactory.createController("+w");

        InitializeGameData data =
                new InitializeGameData(false, "", 100L, "samplePlayer");

        controller.initializeGame(data);
        controller.requestExit();

        assertTimeoutPreemptively(
                Duration.ofSeconds(2),
                controller::run
        );
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            // Initialize Swing components on the EDT.
            GamePanel gamePanel = new GamePanel();
            gamePanel.setPreferredSize(new Dimension(
                    GameSettings.FRAME_WIDTH,
                    GameSettings.FRAME_HEIGHT
            ));

            JFrame frame = new JFrame("Game Integration Test");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(gamePanel);
            frame.pack();
            frame.setLocationRelativeTo(null);

            // Construct game components.
            InputBuffer inputBuffer = new InputBuffer();

            // connect game panel to input buffer
            gamePanel.addKeyListener(inputBuffer);
            gamePanel.setFocusable(true);
            gamePanel.setFocusTraversalKeysEnabled(false);

            World world = new World(
                    new TestStorage(),
                    new TextureFactory()
            );

            GameRenderer renderer = new GameRenderer(
                    new GameView(gamePanel, new GameAudio()),
                    GameSettings.FRAME_WIDTH,
                    GameSettings.FRAME_HEIGHT
            );

            GameControllerBoundary controller =
                    new GameController(world, renderer, inputBuffer);

            InitializeGameData data =
                    new InitializeGameData(
                            false, "", 100L, "samplePlayer"
                    );

            frame.setVisible(true);

            // Initialize and run the game on a dedicated thread.
            Thread gameThread = new Thread(() -> {
                controller.initializeGame(data);
                world.addPlayer("player2");

                renderer.start();

                controller.run();

            }, "GameController");

            gameThread.start();
        });
    }
}
