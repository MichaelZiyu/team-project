
package game.controller;

import common.InputBuffer;
import game.interactor.inputBoundaries.GameWorldBoundary;
import game.interactor.inputData.CommandType;
import game.interactor.inputData.PlayerCommand;
import game.interactor.inputData.WorldState;
import game.gameOutput.GameRendererBoundary;
import game.settings.GameSettings;
import menu.inputData.InitializeGameData;

import javax.swing.SwingUtilities;
import java.awt.AWTEvent;
import java.awt.event.KeyEvent;
import java.util.Objects;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import javax.swing.SwingUtilities;

/**
 * Controls the game lifecycle and coordinates the game loop,
 * rendering, world synchronization, and player input.
 *
 * The controller runs the simulation on a dedicated game thread
 * and publishes renderable snapshots to the renderer.
 */
public class GameController implements GameControllerBoundary {

    private final GameWorldBoundary world;

    private final GameRendererBoundary gameRenderer;

    private final InputBuffer inputListener;
    private Thread gameThread;
    private final BooleanSupplier gameEnded;
    private final Runnable onGameExit;

    private final InputBuffer localInputListener = new InputBuffer();

    /** Thread responsible for running the game loop. */
    private Thread gameThread;

    /**
     * Callback executed on the Swing event dispatch thread
     * when the game loop terminates.
     */
    private final Runnable onGameExit;

    /**
     * Constructs a controller without a game exit callback.
     * Construction does not initialize or start the game.
     */
    public GameController(GameWorldBoundary world,
                          GameRendererBoundary gameRenderer,
                          InputBuffer inputListener) {
        this(world, gameRenderer, inputListener, () -> {});
    }

    /**
     * Constructs a controller with a callback that notifies
     * the outer application when the game session ends.
     *
     * @param world the local game world
     * @param gameRenderer the renderer receiving world snapshots
     * @param inputListener the queue containing local input events
     * @param onGameExit the callback executed when the game loop ends
     */
    public GameController(GameWorldBoundary world,
                          GameRendererBoundary gameRenderer,
                          InputBuffer inputListener,
                          Runnable onGameExit) {

        this.world = Objects.requireNonNull(world);
        this.gameRenderer = Objects.requireNonNull(gameRenderer);
        this.inputListener = Objects.requireNonNull(inputListener);
        this.onGameExit = Objects.requireNonNull(onGameExit);
    }

    /**
     * Publishes the latest world snapshot to the renderer.
     *
     * The renderer maintains an atomic reference to the latest
     * snapshot and consumes it independently on its rendering thread.
     */
    private void render() {
        gameRenderer.submitSnapshot(world.getSnapshot());
    }

    /**
     * Passes the fetched remote world state to the local world.
     */
    private void synchronize() {
        world.synchronize(fetchWorldState());
    }

    /**
     * Placeholder for remote world state retrieval.
     * Currently returns null.
     */
    private WorldState fetchWorldState() {
        // TODO: Fetch and construct the remote WorldState.
        return null;
    }

    /**
     * Dispatches commands accumulated since the previous iteration.
     */
    private void handleCommand() {
        handleLocalCommand();
    }

    /**
     * Drains local input events in FIFO order and forwards
     * valid translated commands to the world.
     */
    private void handleLocalCommand() {
        AWTEvent event;

        while ((event = inputListener.getInput().poll()) != null) {
            CommandType command = translateCommand(event);

            if (command != null) {
                world.handlePlayerCommand(command);
            }
        }
    }

    /**
     * Translates key presses and releases into player commands.
     * Unsupported events or unmapped keys produce null.
     */
    private CommandType translateCommand(AWTEvent event) {
        if (event instanceof KeyEvent keyEvent) {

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

    /**
     * Advances the local world by one simulation tick.
     */
    private void tick() {
        world.tick();
    }

    /**
     * Starts the game loop on a dedicated thread.
     *
     * Repeated calls while the game thread is running have no effect.
     * The world must be initialized before this method is called.
     */
    @Override
    public synchronized void start() {
        if (gameThread != null && gameThread.isAlive()) {
            return;
        }

        gameThread = new Thread(this::run, "GameLoop");
        gameThread.start();
    }

    /**
     * Runs the game loop at GameSettings.FPS ticks per second.
     *
     * Each iteration publishes the current world snapshot,
     * synchronizes remote state, processes player commands,
     * and advances the simulation.
     *
     * The loop terminates when the world ends or the game
     * thread is interrupted. The exit callback is then scheduled
     * on the Swing event dispatch thread.
     *
     * This method blocks the calling thread.
     * Use start() to launch the game asynchronously.
     */
    @Override
    public void run() {
        long nextFrame = System.nanoTime();
        long remainder = 0;

        final long frameTime =
                1_000_000_000L / GameSettings.FPS;

        final long frameRemainder =
                1_000_000_000L % GameSettings.FPS;
        while (!gameEnded.getAsBoolean() && !Thread.currentThread().isInterrupted()) {

        try {
            while (!world.isEnd()
                    && !Thread.currentThread().isInterrupted()) {

                // Publish the current state before advancing the world.
                render();
                synchronize();
                handleCommand();
                tick();

                nextFrame += frameTime;
                remainder += frameRemainder;

                // Carry fractional nanoseconds forward to avoid
                // integer-division timing drift.
                if (remainder >= GameSettings.FPS) {
                    nextFrame++;
                    remainder -= GameSettings.FPS;
                }

                long remaining;

                while ((remaining =
                        nextFrame - System.nanoTime()) > 0) {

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

    /**
     * Initializes the local game world using the supplied data.
     *
     * Must be called before starting the game loop.
     * Does not start either the game or rendering thread.
     */
    @Override
    public void initializeGame(InitializeGameData data) {
        world.initialize(data);
    }
}
