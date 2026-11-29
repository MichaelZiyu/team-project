package game;

import common.InputBuffer;
import game.FakeInputFactory;
import game.controller.GameController;
import game.controller.GameControllerBoundary;
import game.gameOutput.GameRenderer;
import game.interactor.World;
import game.settings.GameSettings;
import menu.GameAudio;
import menu.GamePanel;
import menu.GameView;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.event.KeyEvent;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

public class GameControllerTest {

    @Test
    public void testControllerRunsAndExitsOnEscape() {
        World world = new World();
        GamePanel gamePanel = new GamePanel();
        GameRenderer renderer = new GameRenderer(new GameView(gamePanel, new GameAudio()),
                GameSettings.FRAME_WIDTH,
                GameSettings.FRAME_HEIGHT);

        InputBuffer input = FakeInputFactory.fakeInput("+esc");

        GameController controller = new GameController(world, renderer, input);
        assertTimeoutPreemptively(
                Duration.ofSeconds(2),
                controller::run
        );
    }
}
