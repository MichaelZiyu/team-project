package menu;

import common.InputBuffer;
import game.controller.GameController;
import game.data.GamePersistenceBoundary;
import game.data.TextureFactory;
import game.gameOutput.GameRenderer;
import game.interactor.World;
import game.settings.GameSettings;
import menu.inputData.InitializeGameData;

import game.data.GameStorage;
import game.serverAccess.MultiplayerSession;
import game.serverAccess.ServerInputBoundary;
import menu.interface_adapter.navigation.NavigationViewModel;
import menu.interface_adapter.navigation.ScreenId;
import menu.interface_adapter.save_list.SaveListViewModel;
import java.util.concurrent.ExecutionException;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.*;

import menu.view.InGameMenu;
import menu.view.MultiplayerMenuPanel;
import menu.view.SaveMenuPanel;
import menu.view.SettingsMenuPanel;
import menu.view.StartMenuPanel;

/**
 * Assembles the Swing panels and maps screen IDs to them.
 * Owns the save menu's multiplayer connection while the screen is open.
 */

public class PanelManager {

    private static final System.Logger LOGGER = System.getLogger(PanelManager.class.getName());

    private final JPanel startMenuPanel;
    private final JPanel settingMenuPanel;
    private final SaveMenuPanel loadMenuPanel;
    private final JPanel newWorldPanel;
    private final MultiplayerMenuPanel multiplayerPanel;
    private JPanel gameScreen = new GamePanel();
    private final GameAudio audio = new GameAudio();
    private boolean sessionActive;
    private final NavigationViewModel navigation;
    private final Supplier<ServerInputBoundary> connectToServer;

    /** The game being shared from the M menu: its session, or an attempt to make one. */
    private MultiplayerSession hostSession;
    private Object hostAttempt;

    /** The Multiplayer screen's session, which a visitor's game goes on using. */
    private MultiplayerSession browseSession;
    private Object browseAttempt;

    /** Whether the game being played is a visit to someone else's world. */
    private boolean visiting;

    /** Whether the visit ended because the host left. */
    private boolean hostLeft;

    /** The game being played: its panel, its keys, and the menu laid over it; null between games. */
    private GamePanel playingPanel;
    private InputBuffer playingInput;
    private HeldKeys heldKeys;
    private InGameMenu inGameMenu;
    private GameController playingController;
    private World playingWorld;
    private String playingName;
    private WeatherLightingDebug.Handle debugMenu;

    /** Returns the world currently being played, or null between games. */
    public World currentWorld() {
        return playingWorld;
    }

    private void setDebugMenuVisible(boolean visible) {
        if (debugMenu == null) {
            if (!visible) {
                return;
            }
            debugMenu = WeatherLightingDebug.create(this::currentWorld);
            debugMenu.onClosed(() -> {
                if (inGameMenu != null) {
                    inGameMenu.setDebugMenuVisible(false);
                }
            });
        }
        debugMenu.setVisible(visible);
    }

    public PanelManager(
            StartMenuPanel startMenuPanel, SettingsMenuPanel settingsMenuPanel,
            SaveListViewModel saveList, GamePersistenceBoundary saveStorage, NavigationViewModel navigation,
            Supplier<ServerInputBoundary> connectToServer) {
        this.startMenuPanel = startMenuPanel;
        this.settingMenuPanel = settingsMenuPanel;
        this.navigation = navigation;
        this.connectToServer = connectToServer;
        Runnable onBack = () -> navigation.requestScreen(ScreenId.TITLE);
        this.newWorldPanel = createNewWorldPanel(onBack);
        this.multiplayerPanel = new MultiplayerMenuPanel(onBack, this::joinWorld);
        navigation.addScreenListener(screen -> {
            if (screen == ScreenId.MULTIPLAYER) {
                openBrowsing();
            } else if (screen != ScreenId.GAME) {
                closeBrowsing();
            }
        });
        this.loadMenuPanel = new SaveMenuPanel(
                saveList,
                selectionKey -> loadGame(saveStorage, selectionKey),
                onBack);
    }

    /** Opens the in-game menu if it is closed, or closes it if it is open. */
    private void toggleInGameMenu() {
        if (inGameMenu == null) {
            return;
        }
        if (inGameMenu.isVisible()) {
            closeInGameMenu();
        } else {
            openInGameMenu();
        }
    }

    /**
     * Shows the in-game menu over the game and gives it the keyboard, first
     * letting go of any keys held in the game, so the player stops walking.
     */
    private void openInGameMenu() {
        for (java.awt.event.KeyEvent release : heldKeys.releases(playingPanel)) {
            playingInput.keyReleased(release);
        }
        inGameMenu.setVisible(true);
        inGameMenu.requestFocusInWindow();
    }

    /** Hides the in-game menu and gives the keyboard back to the game. */
    private void closeInGameMenu() {
        if (inGameMenu == null) {
            return;
        }
        inGameMenu.setVisible(false);
        playingPanel.requestFocusInWindow();
    }

    /**
     * The in-game menu's Activate multiplayer toggle. In one's own world it
     * offers the world to others; in someone else's, switching it off leaves.
     */
    private void setMultiplayer(boolean on) {
        if (visiting) {
            if (!on) {
                endGame();
            }
            return;
        }
        if (on) {
            startHosting();
        } else {
            stopHosting();
            inGameMenu.showConnection(InGameMenu.Connection.OFF);
        }
    }

    /** Connects, offers the world being played, and shares the game once offered. */
    private void startHosting() {
        if (hostSession != null || hostAttempt != null) {
            return;
        }
        inGameMenu.showConnection(InGameMenu.Connection.CONNECTING);
        Object attempt = new Object();
        hostAttempt = attempt;
        connect(session -> {
            if (hostAttempt != attempt || playingController == null) {
                // Switched off, or the game ended, while connecting.
                session.close();
                return;
            }
            hostAttempt = null;
            hostSession = session;
            InGameMenu menu = inGameMenu;
            session.setListener(new MultiplayerSession.Listener() {
                @Override
                public void hosted(String worldId) {
                    SwingUtilities.invokeLater(() -> {
                        if (hostSession == session) {
                            menu.showConnection(InGameMenu.Connection.CONNECTED);
                        }
                    });
                }

                @Override
                public void disconnected() {
                    SwingUtilities.invokeLater(() -> {
                        if (hostSession == session) {
                            stopHosting();
                            menu.showConnection(InGameMenu.Connection.FAILED);
                        }
                    });
                }
            });
            session.host(playingName, playingWorld.getSeed(), playingWorld.getSky());
            playingController.setMultiplayer(session, true);
        }, () -> {
            if (hostAttempt == attempt) {
                hostAttempt = null;
                if (inGameMenu != null) {
                    inGameMenu.showConnection(InGameMenu.Connection.FAILED);
                }
            }
        });
    }

    /** Stops sharing the game: the world closes for its visitors. */
    private void stopHosting() {
        hostAttempt = null;
        MultiplayerSession session = hostSession;
        hostSession = null;
        if (session != null) {
            if (playingController != null) {
                playingController.setMultiplayer(null, false);
            }
            session.leave();
            session.close();
        }
    }

    /** The Multiplayer screen opened: connects, if not yet, and asks for the worlds. */
    private void openBrowsing() {
        if (browseSession != null) {
            browseSession.list();
            return;
        }
        if (browseAttempt != null) {
            return;
        }
        multiplayerPanel.showServerUnreachable(false);
        Object attempt = new Object();
        browseAttempt = attempt;
        connect(session -> {
            if (browseAttempt != attempt) {
                session.close();
                return;
            }
            browseAttempt = null;
            browseSession = session;
            session.setListener(browsingListener(session));
            session.list();
        }, () -> {
            if (browseAttempt == attempt) {
                browseAttempt = null;
                multiplayerPanel.showServerUnreachable(true);
            }
        });
    }

    /** Hears the worlds, a join, and the world closing, for the Multiplayer screen's session. */
    private MultiplayerSession.Listener browsingListener(MultiplayerSession session) {
        return new MultiplayerSession.Listener() {
            @Override
            public void worlds(List<MultiplayerSession.WorldInfo> worlds) {
                SwingUtilities.invokeLater(() -> multiplayerPanel.showWorlds(worlds));
            }

            @Override
            public void joined(MultiplayerSession.JoinedWorld world) {
                SwingUtilities.invokeLater(() -> {
                    if (browseSession == session && !sessionActive) {
                        startVisit(world);
                    }
                });
            }

            @Override
            public void closed() {
                SwingUtilities.invokeLater(() -> {
                    if (browseSession == session && visiting) {
                        hostLeft = true;
                        endGame();
                    }
                });
            }

            @Override
            public void disconnected() {
                SwingUtilities.invokeLater(() -> {
                    if (browseSession != session) {
                        return;
                    }
                    browseSession = null;
                    if (visiting) {
                        endGame();
                    } else {
                        multiplayerPanel.showServerUnreachable(true);
                    }
                });
            }
        };
    }

    /** Left the Multiplayer screen, not for a visit: disconnects. */
    private void closeBrowsing() {
        browseAttempt = null;
        MultiplayerSession session = browseSession;
        if (session != null && !visiting) {
            browseSession = null;
            session.close();
        }
    }

    /** The Multiplayer screen's Join button. */
    private void joinWorld(String worldId) {
        if (browseSession != null && !sessionActive) {
            multiplayerPanel.showNote("");
            browseSession.join(worldId);
        }
    }

    /** Starts a visit to someone else's world: a new world from their seed, not saved. */
    private void startVisit(MultiplayerSession.JoinedWorld world) {
        MultiplayerSession session = browseSession;
        startGame(new InitializeGameData(false, null, world.seed(), "visitor"), world.name(),
                new GameStorage(), session, world.sky());
    }

    /** Ends the game being played, as Escape does. */
    private void endGame() {
        if (playingInput != null) {
            playingInput.keyPressed(new java.awt.event.KeyEvent(playingPanel,
                    java.awt.event.KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0,
                    java.awt.event.KeyEvent.VK_ESCAPE, java.awt.event.KeyEvent.CHAR_UNDEFINED));
        }
    }

    /**
     * Connects to the server away from the Swing thread, then, on the Swing
     * thread, hands over a session or says it failed.
     */
    private void connect(Consumer<MultiplayerSession> onConnected, Runnable onFailed) {
        new SwingWorker<ServerInputBoundary, Void>() {
            @Override
            protected ServerInputBoundary doInBackground() {
                return connectToServer.get();
            }

            @Override
            protected void done() {
                try {
                    onConnected.accept(new MultiplayerSession(get()));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    onFailed.run();
                } catch (ExecutionException | RuntimeException exception) {
                    LOGGER.log(System.Logger.Level.WARNING,
                            "Could not connect to the multiplayer server", exception);
                    onFailed.run();
                }
            }
        }.execute();
    }

    public JPanel panelFor(ScreenId screen) {
        return switch (screen) {
            case TITLE -> startMenuPanel;
            case SAVES -> loadMenuPanel;
            case MULTIPLAYER -> multiplayerPanel;
            case NEW_WORLD -> newWorldPanel;
            case SETTINGS -> settingMenuPanel;
            case GAME -> gameScreen;
        };
    }

    /** Loads a save and plays it. */
    private void loadGame(GamePersistenceBoundary saveStorage, String selectionKey) {
        startGame(new InitializeGameData(true, selectionKey, 0L, null), selectionKey,
                saveStorage, null, null);
    }

    /**
     * Builds a game off the Swing thread, then starts both game threads: a
     * save of one's own, or, given a session, a visit to someone else's world.
     *
     * @param data how to make the world
     * @param name the world's name, offered to others when hosting
     * @param storage where saves are loaded from
     * @param visit the session to visit through, or null for one's own world
     * @param sky the host's time and weather to start with, when visiting
     */
    private void startGame(InitializeGameData data, String name, GamePersistenceBoundary storage,
            MultiplayerSession visit, String sky) {
        if (sessionActive) {
            return;
        }
        sessionActive = true;
        loadMenuPanel.setLoading(true);

        GameSettings.FRAME_WIDTH = WindowManager.FRAME_WIDTH;
        GameSettings.FRAME_HEIGHT = WindowManager.FRAME_HEIGHT;
        GamePanel panel = new GamePanel();
        InputBuffer input = new InputBuffer();
        HeldKeys held = new HeldKeys();
        panel.addKeyListener(input);
        panel.addKeyListener(held);
        panel.setFocusable(true);
        panel.setFocusTraversalKeysEnabled(false);
        World world = new World(storage, new TextureFactory());
        GameRenderer renderer = new GameRenderer(new GameView(panel, audio),
                GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT);
        InGameMenu menu = new InGameMenu(this::setMultiplayer, this::setDebugMenuVisible, this::closeInGameMenu);
        GameController controller = new GameController(world, renderer, input,
                () -> gameEnded(renderer), this::toggleInGameMenu);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.initializeGame(data);
                if (sky != null) {
                    world.applySky(sky);
                }
                // Build the first frame here so restoration/rendering failures remain load failures.
                renderer.submitSnapshot(world.getSnapshot());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    playingPanel = panel;
                    playingInput = input;
                    heldKeys = held;
                    inGameMenu = menu;
                    playingController = controller;
                    playingWorld = world;
                    playingName = name;
                    visiting = visit != null;
                    hostLeft = false;
                    if (visiting) {
                        controller.setMultiplayer(visit, false);
                        menu.showConnection(InGameMenu.Connection.CONNECTED);
                    }
                    gameScreen = new GameScreen(panel, menu);
                    navigation.requestScreen(ScreenId.GAME);
                    renderer.start();
                    controller.start();
                    SwingUtilities.invokeLater(panel::requestFocusInWindow);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    startFailed(exception, visit != null);
                } catch (ExecutionException | RuntimeException exception) {
                    renderer.stop();
                    startFailed(exception instanceof ExecutionException ? exception.getCause() : exception,
                            visit != null);
                } finally {
                    loadMenuPanel.setLoading(false);
                }
            }
        }.execute();
    }

    /** The game ended, by Escape or the host leaving: back to where it was started from. */
    private void gameEnded(GameRenderer renderer) {
        renderer.stop();
        stopHosting();
        if (debugMenu != null) {
            debugMenu.setVisible(false);
        }
        boolean wasVisit = visiting;
        inGameMenu = null;
        playingPanel = null;
        playingInput = null;
        heldKeys = null;
        playingController = null;
        playingWorld = null;
        playingName = null;
        visiting = false;
        sessionActive = false;
        if (!wasVisit) {
            navigation.requestScreen(ScreenId.SAVES);
            return;
        }
        if (browseSession != null && !hostLeft) {
            browseSession.leave();
        }
        multiplayerPanel.showNote(hostLeft ? "The host left the world." : "");
        navigation.requestScreen(ScreenId.MULTIPLAYER);
    }

    private void startFailed(Throwable exception, boolean wasVisit) {
        if (wasVisit) {
            sessionActive = false;
            LOGGER.log(System.Logger.Level.WARNING, "Could not start the visit", exception);
            multiplayerPanel.showNote("Could not start that world.");
            navigation.requestScreen(ScreenId.MULTIPLAYER);
            return;
        }
        loadFailed(exception);
    }

    private void loadFailed(Throwable exception) {
        sessionActive = false;
        navigation.requestScreen(ScreenId.SAVES);
        System.getLogger(PanelManager.class.getName())
                .log(System.Logger.Level.WARNING, "Could not load the selected world", exception);
        loadMenuPanel.showLoadError("Could not load the selected world. Check that the save is compatible.");
    }

    private static JPanel createNewWorldPanel(Runnable onBack) {
        JPanel panel = new JPanel();
        JButton back = new JButton("Back");
        back.addActionListener(event -> onBack.run());
        panel.add(new JLabel("No saved worlds found."));
        panel.add(back);
        return panel;
    }


    /** The game panel, with the in-game menu laid over its middle when it is open. */
    private static final class GameScreen extends JPanel {

        private final GamePanel game;
        private final InGameMenu menu;

        GameScreen(GamePanel game, InGameMenu menu) {
            super(null);
            this.game = game;
            this.menu = menu;
            menu.setVisible(false);
            // Added first, so it is drawn over the game.
            add(menu);
            add(game);
        }

        /** The menu overlaps the game, so a repaint of the game must repaint the menu too. */
        @Override
        public boolean isOptimizedDrawingEnabled() {
            return false;
        }

        @Override
        public void doLayout() {
            game.setBounds(0, 0, getWidth(), getHeight());
            java.awt.Dimension size = menu.getPreferredSize();
            menu.setBounds((getWidth() - size.width) / 2, (getHeight() - size.height) / 2,
                    size.width, size.height);
        }
    }
}
