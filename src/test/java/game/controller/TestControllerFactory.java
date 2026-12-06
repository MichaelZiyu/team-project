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

/**
 * Factory for creating game controllers with controlled input
 * for testing purposes.
 *
 * Uses real game components and supports synthetic input events.
 */
public final class TestControllerFactory {

    private TestControllerFactory() {
    }

    /**
     * Creates a controller with a sequence of synthetic input events.
     *
     * @param inputs the ordered input commands
     * @return the constructed controller
     */
    public static GameControllerBoundary createController(String[] inputs) {
        return createController(TestInputFactory.createInput(inputs));
    }

    /**
     * Creates a controller with a single synthetic input event.
     *
     * @param input the input command
     * @return the constructed controller
     */
    public static GameControllerBoundary createController(String input) {
        return createController(TestInputFactory.createInput(input));
    }

    /**
     * Creates a controller with an initially empty input buffer.
     *
     * @return the constructed controller
     */
    public static GameControllerBoundary createController() {
        return createController(new InputBuffer());
    }

    /**
     * Constructs a controller using real game components and
     * the specified input buffer.
     *
     * @param inputBuffer the input buffer consumed by the controller
     * @return the constructed controller
     */
    private static GameControllerBoundary createController(InputBuffer inputBuffer) {
        World world = new World(new TestStorage(), new TextureFactory());
        GamePanel gamePanel = new GamePanel();

        GameRenderer renderer = new GameRenderer(
                new GameView(gamePanel, new GameAudio()),
                GameSettings.FRAME_WIDTH,
                GameSettings.FRAME_HEIGHT
        );

        return new GameController(world, renderer, inputBuffer);
    }
}