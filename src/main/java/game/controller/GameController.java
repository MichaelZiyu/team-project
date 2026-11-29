package game.controller;

import common.InputBuffer;
import game.interactor.inputBoundaries.*;
import game.interactor.inputData.CommandType;
import game.interactor.inputData.PlayerCommand;
import game.interactor.inputData.WorldState;
import game.gameOutput.GameRendererBoundary;
import game.settings.GameSettings;
import menu.inputData.InitializeGameData;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.concurrent.locks.LockSupport;

/**
 * Controller of the game
 * Responsible for controlling frame rate, calling renderer, synchronize local and remote game data,
 * and let the game handle command from players
 */
public class GameController implements GameControllerBoundary{

    private GameWorldBoundary world;

    private GameRendererBoundary gameRenderer;
    // game snapshot knows an input data structure that game renderer relies on

    private InputBuffer inputListener;


    /** Stores the world, renderer port and input queue. Construction does not start a game loop. */
    public GameController(GameWorldBoundary world,
                          GameRendererBoundary gameRenderer,
                          InputBuffer inputListener) {

        this.world = world;
        this.gameRenderer = gameRenderer;
        this.inputListener = inputListener;

    }
    /**
     * submit a game snapshot to renderer
     * for more details about renderer, see GameRendererBoundary
     */
    private void render() {
        // renderer maintains an atomic reference inside class.
        // .submitSnapshot method submit the newest snapshot to the renderer
        gameRenderer.submitSnapshot(world.getSnapshot());
    }

    /** Passes the fetched remote state to the world. Fetching currently returns null. */
    private void synchronize() {
        world.synchronize(fetchWorldState());
    }

    /** Placeholder for remote state retrieval. Currently returns null. */
    private WorldState fetchWorldState() {
        //fetch string from server and build a WorldState object
        return null;
    }

    /** Dispatches the local input accumulated since the previous iteration. */
    private void handleCommand() {
        handleLocalCommand();
    }

    /** Drains queued events in FIFO order and forwards translated commands to the world. */
    private void handleLocalCommand() {
        AWTEvent event;

        while ((event = inputListener.getInput().poll()) != null) {
            CommandType command = translateLocalCommand(event);
            world.handlePlayerCommand(command);
        }
    }

    /** Translates key presses/releases using AWT key text. Other event types return null. */
    private CommandType translateLocalCommand(AWTEvent event) {
        if (event instanceof KeyEvent) {
            KeyEvent keyEvent = (KeyEvent) event;

            String key = KeyEvent.getKeyText(keyEvent.getKeyCode())
                    .toLowerCase();

            if (keyEvent.getID() == KeyEvent.KEY_PRESSED) {
                return PlayerCommand.getCommand("+" + key);
            } else if (keyEvent.getID() == KeyEvent.KEY_RELEASED) {
                return PlayerCommand.getCommand("-" + key);
            }
        }

        return null;
    }

    /** Advances the world by one simulation tick. */
    private void tick() {
        world.tick();
    }

    /**
     * Runs until the world ends, at GameSettings.FPS ticks per second. Blocks the calling thread.
     */
    @Override
    public void run() {
        long nextFrame = System.nanoTime();
        long remainder = 0;

        final long frameTime = 1_000_000_000L / GameSettings.FPS;
        final long frameRemainder = 1_000_000_000L % GameSettings.FPS;

        while (!world.isEnd()) {

            // Publish the previous state before synchronization, input handling and the next tick.
            render();
            synchronize();
            handleCommand();
            tick();


            nextFrame += frameTime;
            remainder += frameRemainder;

            // Carry fractional nanoseconds forward to avoid integer-division timing drift.
            if (remainder >= GameSettings.FPS) {
                nextFrame++;
                remainder -= GameSettings.FPS;
            }

            long remaining;

            while ((remaining = nextFrame - System.nanoTime()) > 0) {
                LockSupport.parkNanos(remaining);

                if (Thread.currentThread().isInterrupted()) {
                    return;
                }
            }
        }
    }

    @Override
    /** Initialization hook. Currently performs no work and does not initialize the world. */
    public void initializeGame(InitializeGameData data) {
        // initialize the game
        // calling boundaries

        world.initialize(data);
    }
}
