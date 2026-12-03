package menu;

import common.InputBuffer;
import game.controller.GameController;
import game.data.GamePersistenceBoundary;
import game.data.TextureFactory;
import game.gameOutput.GameRenderer;
import game.interactor.World;
import game.settings.GameSettings;
import menu.inputData.InitializeGameData;

import game.serverAccess.ServerInputBoundary;
import menu.interface_adapter.navigation.NavigationViewModel;
import menu.interface_adapter.navigation.ScreenId;
import menu.interface_adapter.save_list.SaveListViewModel;
import java.net.http.WebSocket;
import java.util.concurrent.ExecutionException;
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
    private final JPanel multiplayerPanel;
    private JPanel gameScreen = new GamePanel();
    private final GameAudio audio = new GameAudio();
    private boolean sessionActive;
    private final NavigationViewModel navigation;
    private final Supplier<ServerInputBoundary> connectToServer;
    private SwingWorker<ServerInputBoundary, Void> connectionAttempt;
    private ServerInputBoundary multiplayerConnection;

    /** The game being played: its panel, its keys, and the menu laid over it; null between games. */
    private GamePanel playingPanel;
    private InputBuffer playingInput;
    private HeldKeys heldKeys;
    private InGameMenu inGameMenu;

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
        this.multiplayerPanel = new MultiplayerMenuPanel(onBack);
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

    /** The in-game menu's Activate multiplayer toggle. */
    private void setMultiplayer(boolean on) {
        if (on) {
            connectMultiplayer();
        } else {
            leaveMultiplayer();
        }
    }

    private void connectMultiplayer() {
        if (connectionAttempt != null || multiplayerConnection != null) {
            return;
        }
        inGameMenu.showConnection(InGameMenu.Connection.CONNECTING);
        connectionAttempt = new SwingWorker<>() {
            @Override
            protected ServerInputBoundary doInBackground() {
                return connectToServer.get();
            }

            @Override
            protected void done() {
                finishMultiplayerConnection(this);
            }
        };
        connectionAttempt.execute();
    }

    private void finishMultiplayerConnection(SwingWorker<ServerInputBoundary, Void> attempt) {
        try {
            ServerInputBoundary connection = attempt.get();

            if (connectionAttempt != attempt || inGameMenu == null) {
                // Turned off, or the game ended, while connecting.
                connection.closeConnection(WebSocket.NORMAL_CLOSURE, "Multiplayer turned off");
                return;
            }

            multiplayerConnection = connection;
            inGameMenu.showConnection(InGameMenu.Connection.CONNECTED);
        } catch (InterruptedException | ExecutionException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            if (connectionAttempt == attempt) {
                LOGGER.log(System.Logger.Level.WARNING,
                        "Could not connect to the multiplayer server", exception);
                if (inGameMenu != null) {
                    inGameMenu.showConnection(InGameMenu.Connection.FAILED);
                }
            }
        } finally {
            if (connectionAttempt == attempt) {
                connectionAttempt = null;
            }
        }
    }

    private void leaveMultiplayer() {
        // A connection opened by a pending worker is closed when that worker finishes.
        connectionAttempt = null;
        ServerInputBoundary connection = multiplayerConnection;
        multiplayerConnection = null;
        if (connection != null) {
            connection.closeConnection(WebSocket.NORMAL_CLOSURE, "Multiplayer turned off");
        }
        if (inGameMenu != null) {
            inGameMenu.showConnection(InGameMenu.Connection.OFF);
        }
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

    /** Restores runtime resources off the EDT, then starts both game threads. */
    private void loadGame(GamePersistenceBoundary saveStorage, String selectionKey) {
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
        World world = new World(saveStorage, new TextureFactory());
        GameRenderer renderer = new GameRenderer(new GameView(panel, audio),
                GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT);
        InGameMenu menu = new InGameMenu(this::setMultiplayer, this::closeInGameMenu);
        GameController controller = new GameController(world, renderer, input, () -> {
            renderer.stop();
            leaveMultiplayer();
            inGameMenu = null;
            playingPanel = null;
            playingInput = null;
            heldKeys = null;
            sessionActive = false;
            navigation.requestScreen(ScreenId.SAVES);
        }, this::toggleInGameMenu);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.initializeGame(new InitializeGameData(true, selectionKey, 0L, null));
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
                    gameScreen = new GameScreen(panel, menu);
                    navigation.requestScreen(ScreenId.GAME);
                    renderer.start();
                    controller.start();
                    SwingUtilities.invokeLater(panel::requestFocusInWindow);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    loadFailed(exception);
                } catch (ExecutionException | RuntimeException exception) {
                    renderer.stop();
                    loadFailed(exception instanceof ExecutionException ? exception.getCause() : exception);
                } finally {
                    loadMenuPanel.setLoading(false);
                }
            }
        }.execute();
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
