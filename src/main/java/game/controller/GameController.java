
package game.controller;

import common.GameThreads;
import common.InitializeGameData;
import common.InputBuffer;
import game.gameoutput.GameRendererBoundary;
import game.interactor.gamemodel.Skin;
import game.interactor.inputboundaries.GameWorldBoundary;
import game.interactor.inputdata.TravelCommand;
import game.interactor.outputdata.TravelOffer;
import game.interactor.outputdata.WorldAtlas;
import game.interactor.inputdata.CommandType;
import game.interactor.inputdata.PlayerCommand;
import game.interactor.inputdata.SkinCommand;
import game.interactor.inputdata.WorldState;
import game.interactor.outputdata.commands.SystemCommand;
import game.serveraccess.MultiplayerSession;
import game.settings.GameSettings;
import java.awt.AWTEvent;
import java.awt.event.KeyEvent;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import javax.swing.SwingUtilities;

/**
 * Controls the game lifecycle and coordinates the game loop,
 * rendering, world synchronization, and player input.
 *
 * <p>The controller runs the simulation on a dedicated game thread
 * and publishes renderable snapshots to the renderer.
 */
public class GameController implements GameControllerBoundary {

  private final GameWorldBoundary world;

  private final GameRendererBoundary gameRenderer;

  private final InputBuffer inputListener;

  /** Whether the game loop has been started and has not ended. */
  private final AtomicBoolean running = new AtomicBoolean();

  /**
   * Callback executed on the Swing event dispatch thread
   * when the game loop terminates.
   */
  private final Runnable onGameExit;

  /** Set from any thread to end the game at the loop's next command step. */
  private volatile boolean exitRequested;

  /**
   * Callback executed on the Swing event dispatch thread
   * when the player asks for the in-game menu.
   */
  private final Runnable onMenu;

  /**
   * Callback executed on the Swing event dispatch thread
   * when the player dies, or is dead when the game starts.
   */
  private final Runnable onDeath;

  /** Set from any thread to bring the player back to life at the loop's next command step. */
  private volatile boolean respawnRequested;

  /** The skin to put on at the loop's next command step, set from any thread; null for none. */
  private final AtomicReference<Skin> requestedSkin = new AtomicReference<>();

  /** Shows the player maps: to look at, or to travel between save points. */
  private final WorldMapScreens maps;

  /** Where the player asked to travel to, until the loop's next command step; or null. */
  private final AtomicReference<TravelCommand> requestedTravel = new AtomicReference<>();

  /** Whether the world stands still, unless it is shared. */
  private volatile boolean paused;

  /** Whether the player's present death has been reported; only touched by the game loop. */
  private boolean deathReported;

  /** The multiplayer session the game is shared through; null when it is not. */
  private volatile MultiplayerSession multiplayer;

  /** Whether this game hosts its multiplayer world. */
  private volatile boolean hosting;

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
    this(world, gameRenderer, inputListener, onGameExit, () -> {});
  }

  /**
   * Constructs a controller that also tells the outer application
   * when the player asks for the in-game menu.
   *
   * @param world the local game world
   * @param gameRenderer the renderer receiving world snapshots
   * @param inputListener the queue containing local input events
   * @param onGameExit the callback executed when the game loop ends
   * @param onMenu the callback executed when the player asks for the menu
   */
  public GameController(GameWorldBoundary world,
              GameRendererBoundary gameRenderer,
              InputBuffer inputListener,
              Runnable onGameExit,
              Runnable onMenu) {
    this(world, gameRenderer, inputListener, onGameExit, onMenu, () -> {});
  }

  /**
   * Creates a controller with no maps to show.
   *
   * @param onDeath the callback executed when the player dies, or starts the game dead
   */
  public GameController(GameWorldBoundary world,
              GameRendererBoundary gameRenderer,
              InputBuffer inputListener,
              Runnable onGameExit,
              Runnable onMenu,
              Runnable onDeath) {
    this(world, gameRenderer, inputListener, onGameExit, onMenu, onDeath, WorldMapScreens.NONE);
  }

  /**
   * Constructs a controller that also tells the outer application
   * when the player dies, and shows them maps.
   *
   * @param world the local game world
   * @param gameRenderer the renderer receiving world snapshots
   * @param inputListener the queue containing local input events
   * @param onGameExit the callback executed when the game loop ends
   * @param onMenu the callback executed when the player asks for the menu
   * @param onDeath the callback executed when the player dies, or starts the game dead
   * @param maps shows the player a map as they ask for one, or to travel between save points
   */
  public GameController(GameWorldBoundary world,
              GameRendererBoundary gameRenderer,
              InputBuffer inputListener,
              Runnable onGameExit,
              Runnable onMenu,
              Runnable onDeath,
              WorldMapScreens maps) {

    this.world = Objects.requireNonNull(world);
    this.gameRenderer = Objects.requireNonNull(gameRenderer);
    this.inputListener = Objects.requireNonNull(inputListener);
    this.onGameExit = Objects.requireNonNull(onGameExit);
    this.onMenu = Objects.requireNonNull(onMenu);
    this.onDeath = Objects.requireNonNull(onDeath);
    this.maps = Objects.requireNonNull(maps);
  }

  /**
   * Publishes the latest world snapshot to the renderer.
   *
   * <p>The renderer maintains an atomic reference to the latest
   * snapshot and consumes it independently on its rendering thread.
   */
  private void render() {
    gameRenderer.submitSnapshot(world.getSnapshot());
  }

  /**
   * Sends the local world's state to the server, and passes the
   * fetched remote world state to the local world. Without a server,
   * the local world gets its own state back.
   */
  void synchronize() {
    WorldState local = world.getLocalState();
    MultiplayerSession session = multiplayer;
    world.setServerId(session == null ? null : session.playerId());
    if (session == null) {
      world.synchronize(local);
      return;
    }
    String localId = local.getState().keySet().iterator().next();
    try {
      session.sendState((String) local.getState().get(localId));
      for (SystemCommand command : local.getCommands()) {
        session.sendCommand(command.rename(localId, session.playerId()).format());
      }
      if (hosting) {
        // Every loop, so a lightning strike reaches the visitors at once.
        session.sendSky(world.getSky());
        session.sendMobs(world.getMobs().getState());
      }
    } catch (RuntimeException lost) {
      // A message that could not be sent is replaced by the next; keep playing.
    }
    world.synchronize(fetchWorldState(session, localId));
    if (!hosting) {
      world.applySky(session.latestSky());
    }
  }

  /** Removes other computers' players, who are gone once the game is no longer shared. */
  private void removeOthers() {
    world.setServerId(null);
    world.synchronize(new WorldState());
  }

  @Override
  public void setMultiplayer(MultiplayerSession session, boolean host) {
    this.hosting = host;
    this.multiplayer = session;
    world.setVisiting(session != null && !host);
  }

  /**
   * Returns the newest state of everyone other computers decide about, and the
   * commands that came since the last time, as the session heard them
   * from the server.
   *
   * @param localId what the local world calls this computer's player
   */
  private static WorldState fetchWorldState(MultiplayerSession session, String localId) {
    WorldState state = new WorldState(session.latestEntities());
    state.addCommands(session.takeCommands().stream()
        .map(SystemCommand::parse)
        .filter(Objects::nonNull)
        .map(command -> command.rename(session.playerId(), localId))
        .toList());
    return state;
  }

  /**
   * Dispatches commands accumulated since the previous iteration.
   */
  private void handleCommand() {
    handleLocalCommand();
    if (exitRequested) {
      exitRequested = false;
      world.handlePlayerCommand(PlayerCommand.OtherCommandType.EXIT);
    }
    if (respawnRequested) {
      respawnRequested = false;
      world.handlePlayerCommand(PlayerCommand.OtherCommandType.RESPAWN);
      // Dying again, even at once, is another death.
      deathReported = false;
    }
    Skin skin = requestedSkin.getAndSet(null);
    if (skin != null) {
      world.handlePlayerCommand(new SkinCommand(skin));
    }
    TravelCommand travel = requestedTravel.getAndSet(null);
    if (travel != null) {
      world.handlePlayerCommand(travel);
    }
  }

  /** Offers the player to travel between save points, each time they ask. */
  private void checkTravel() {
    TravelOffer offer = world.takeTravelOffer();
    if (offer != null) {
      SwingUtilities.invokeLater(() -> maps.offerTravel(offer));
    }
  }

  /** Shows the player a map of the world around them, made here, on the game's thread. */
  private void openMap() {
    WorldAtlas atlas = world.openAtlas();
    if (atlas != null) {
      SwingUtilities.invokeLater(() -> maps.showMap(atlas));
    }
  }

  /** Checks whether the player is dead, and reports each death once. */
  private void checkDeath() {
    boolean dead = world.isPlayerDead();
    if (dead && !deathReported) {
      SwingUtilities.invokeLater(onDeath);
    }
    deathReported = dead;
  }

  @Override
  public void requestExit() {
    exitRequested = true;
  }

  @Override
  public void requestRespawn() {
    respawnRequested = true;
  }

  @Override
  public void requestTravel(double arrivalX, double arrivalY) {
    requestedTravel.set(new TravelCommand(arrivalX, arrivalY));
  }

  @Override
  public void requestSkin(Skin skin) {
    requestedSkin.set(skin);
  }

  @Override
  public void setPaused(boolean paused) {
    this.paused = paused;
  }

  /**
   * Drains local input events in FIFO order and forwards
   * valid translated commands to the world.
   */
  private void handleLocalCommand() {
    AWTEvent event;

    while ((event = inputListener.getInput().poll()) != null) {
      CommandType command = translateCommand(event);

      if (command == PlayerCommand.OtherCommandType.MENU) {
        // The menu belongs to the outer application, not the world.
        SwingUtilities.invokeLater(onMenu);
      } else if (command == PlayerCommand.OtherCommandType.MAP) {
        openMap();
      } else if (command != null) {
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

      String key = keyName(keyEvent.getKeyCode());
      if (key == null) {
        return null;
      }

      if (keyEvent.getID() == KeyEvent.KEY_PRESSED) {
        return PlayerCommand.getCommand("+" + key);

      } else if (keyEvent.getID() == KeyEvent.KEY_RELEASED) {
        return PlayerCommand.getCommand("-" + key);
      }
    }

    return null;
  }

  /**
   * Names a key the way the command map spells it, from its key code.
   *
   * <p>The key code is the same on every platform and in every language,
   * unlike the key's display text: on a Mac, for example, Java shows
   * Shift and Escape as symbols rather than words, which never matched
   * the command map, so those keys did nothing there.
   *
   * @param keyCode the key's code, such as KeyEvent.VK_ESCAPE
   * @return the key's name, such as "esc", "shift" or "w";
   *         null for a key the game has no name for
   */
  static String keyName(int keyCode) {
    if (keyCode >= KeyEvent.VK_A && keyCode <= KeyEvent.VK_Z) {
      return String.valueOf((char) ('a' + keyCode - KeyEvent.VK_A));
    }
    if (keyCode >= KeyEvent.VK_0 && keyCode <= KeyEvent.VK_9) {
      return String.valueOf((char) ('0' + keyCode - KeyEvent.VK_0));
    }
    return switch (keyCode) {
      case KeyEvent.VK_ESCAPE -> "esc";
      case KeyEvent.VK_SHIFT -> "shift";
      case KeyEvent.VK_CONTROL -> "ctrl";
      case KeyEvent.VK_ALT -> "alt";
      case KeyEvent.VK_SPACE -> "space";
      case KeyEvent.VK_ENTER -> "enter";
      case KeyEvent.VK_TAB -> "tab";
      case KeyEvent.VK_UP -> "up";
      case KeyEvent.VK_DOWN -> "down";
      case KeyEvent.VK_LEFT -> "left";
      case KeyEvent.VK_RIGHT -> "right";
      default -> null;
    };
  }

  /**
   * Advances the local world by one simulation tick.
   */
  private void tick() {
    world.tick();
  }

  /**
   * Starts the game loop on one of the application's threads (GameThreads).
   *
   * <p>Repeated calls while the game loop is running have no effect.
   * The world must be initialized before this method is called.
   */
  @Override
  public void start() {
    if (!running.compareAndSet(false, true)) {
      return;
    }

    GameThreads.loops().execute(() -> {
      try {
        run();
      } finally {
        running.set(false);
      }
    });
  }

  /**
   * Runs the game loop at GameSettings.FPS ticks per second.
   *
   * <p>Each iteration publishes the current world snapshot,
   * synchronizes remote state, processes player commands,
   * and advances the simulation, unless it is paused.
   *
   * <p>The loop terminates when the world ends or the game
   * thread is interrupted. The exit callback is then scheduled
   * on the Swing event dispatch thread.
   *
   * <p>This method blocks the calling thread.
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

    try {
      while (!world.isEnd()
          && !Thread.currentThread().isInterrupted()) {

        // Publish the current state before advancing the world.
        render();
        // Decided once: what happens in a tick is carried out once, before the next one.
        boolean standsStill = paused && multiplayer == null;
        if (standsStill) {
          removeOthers();
        } else {
          synchronize();
        }
        handleCommand();
        if (standsStill) {
          world.applyRequests();
        } else {
          tick();
        }
        checkDeath();
        checkTravel();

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
            return;
          }
        }
      }
    } finally {
      // Notify the outer application without performing
      // Swing operations directly on the game thread.
      SwingUtilities.invokeLater(onGameExit);
    }
  }

  /**
   * Initializes the local game world using the supplied data.
   *
   * <p>Must be called before starting the game loop.
   * Does not start either the game or rendering thread.
   */
  @Override
  public void initializeGame(InitializeGameData data) {
    world.initialize(data);
  }
}
