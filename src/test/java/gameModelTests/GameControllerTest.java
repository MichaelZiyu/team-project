package gameModelTests;

import common.InputBuffer;
import game.controller.GameController;
import game.controller.GameControllerBoundary;
import game.gameOutput.GameRenderer;
import game.interactor.World;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.event.KeyEvent;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

public class GameControllerTest {

    @Test
    public void testControllerRunsAndExitsOnEscape() {
        World world = new World();
        GameRenderer renderer = new GameRenderer();
        InputBuffer input = new InputBuffer();
        input.keyPressed(new KeyEvent(
                new JPanel(),
                KeyEvent.KEY_PRESSED,
                System.currentTimeMillis(),
                0,
                KeyEvent.VK_ESCAPE,
                KeyEvent.CHAR_UNDEFINED
        ));
        GameController controller = new GameController(world, renderer, input);
        assertTimeoutPreemptively(
                Duration.ofSeconds(2),
                controller::run
        );
    }
}
