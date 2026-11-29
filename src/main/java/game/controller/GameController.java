package game.controller;

import common.InputBuffer;
import game.gameOutput.GameRenderer;
import game.interactor.World;
import game.interactor.inputBoundaries.*;
import game.interactor.inputData.LocalPlayerCommand;
import game.interactor.inputData.WorldState;
import game.gameOutput.GameRendererBoundary;
import game.settings.GameSettings;
import menu.inputData.InitializeGameData;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import javax.swing.SwingUtilities;

/**
 * Controller of the game
 * Responsible for controlling frame rate, calling renderer, synchronize local and remote game data,
 * and let the game handle command from players
 */
public class GameController implements GameControllerBoundary{

    private GameCommandBoundary commandBoundary;
    private GameSynchronizationBoundary synchronizer;
    private GameTickBoundary gameTick;
    private InitializeWorldBoundary worldInitializer;

    private GameRendererBoundary gameRenderer;
    private GameSnapshotBoundary gameSnapshot;
    // game snapshot knows an input data structure that game renderer relies on

    private Thread gameThread;
    private final BooleanSupplier gameEnded;
    private final Runnable onGameExit;

    private final InputBuffer localInputListener = new InputBuffer();


    public GameController(GameCommandBoundary commandBoundary,
                          GameSynchronizationBoundary synchronizer,
                          GameTickBoundary gameTick,
                          GameRendererBoundary gameRenderer,
                          GameSnapshotBoundary gameSnapshot,
                          BooleanSupplier gameEnded,
                          Runnable onGameExit,
                          InitializeWorldBoundary worldInitializer) {

        this.commandBoundary = commandBoundary;
        this.synchronizer = synchronizer;
        this.gameTick = gameTick;
        this.gameRenderer = gameRenderer;
        this.gameSnapshot = gameSnapshot;
        this.gameEnded = gameEnded;
        this.onGameExit = onGameExit;
        this.worldInitializer = worldInitializer;

    }
    /**
     * submit a game snapshot to renderer
     * for more details about renderer, see GameRendererBoundary
     */
    private void render() {
        // renderer maintains an atomic reference inside class.
        // .submitSnapshot method submit the newest snapshot to the renderer
        gameRenderer.submitSnapshot(gameSnapshot.getSnapshot());
    }

    private void synchronize() {
        synchronizer.synchronize(fetchWorldState());
    }

    private WorldState fetchWorldState() {
        //fetch string from server and build a WorldState object
        return null;
    }

    private void handleCommand() {
        handleLocalCommand();
        handleRemoteCommand();
    }

    private void handleLocalCommand() {
        AWTEvent event;

        while ((event = localInputListener.getInput().poll()) != null) {
            LocalPlayerCommand command = translateLocalCommand(event);
            commandBoundary.handleLocalPlayerCommand(command);
        }
    }

    private LocalPlayerCommand translateLocalCommand(AWTEvent event) {
        if (event instanceof KeyEvent) {
            KeyEvent keyEvent = (KeyEvent) event;

            String key = KeyEvent.getKeyText(keyEvent.getKeyCode())
                    .toLowerCase();

            if (keyEvent.getID() == KeyEvent.KEY_PRESSED) {
                return new LocalPlayerCommand("+" + key);
            } else if (keyEvent.getID() == KeyEvent.KEY_RELEASED) {
                return new LocalPlayerCommand("-" + key);
            }
        }

        return null;
    }

    private void handleRemoteCommand() {

    }

    private void tick() {
        gameTick.tick();
    }

    /**
     * run the game by having a loop that updates the game 60 fps
     */
    @Override
    public void run() {
        long nextFrame = System.nanoTime();
        long remainder = 0;

        final long frameTime = 1_000_000_000L / GameSettings.FPS;
        final long frameRemainder = 1_000_000_000L % GameSettings.FPS;

        while (!gameEnded.getAsBoolean() && !Thread.currentThread().isInterrupted()) {

            // the only execution part
            render();
            synchronize();
            handleCommand();
            tick();


            nextFrame += frameTime;
            remainder += frameRemainder;

            if (remainder >= GameSettings.FPS) {
                nextFrame++;
                remainder -= GameSettings.FPS;
            }

            long remaining;

            while ((remaining = nextFrame - System.nanoTime()) > 0) {
                LockSupport.parkNanos(remaining);

                if (Thread.currentThread().isInterrupted()) {
                    break;
                }
            }
        } // end of game loop

        SwingUtilities.invokeLater(onGameExit);
    } // end of run()

    /**
     * start the game loop on a thread
     */
    @Override
    public synchronized void start() {
        if (gameThread != null && gameThread.isAlive()) {
            return;
        }

        gameThread = new Thread(this::run, "GameLoop");
        gameThread.start();
    }

    @Override
    public void initializeGame(InitializeGameData data) {
        // initialize the game
        worldInitializer.initialize(data);
        // calling boundaries
    }
}
