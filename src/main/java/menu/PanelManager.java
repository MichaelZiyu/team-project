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
    private GamePanel gamePanel = new GamePanel();
    private final GameAudio audio = new GameAudio();
    private boolean sessionActive;
    private final NavigationViewModel navigation;
    private final Supplier<ServerInputBoundary> connectToServer;
    private SwingWorker<ServerInputBoundary, Void> connectionAttempt;
    private ServerInputBoundary multiplayerConnection;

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
        this.loadMenuPanel = new SaveMenuPanel(
                saveList,
                selectionKey -> loadGame(saveStorage, selectionKey),
                this::connectMultiplayer,
                onBack);
        navigation.addScreenListener(screen -> {
            if (screen != ScreenId.SAVES) {
                leaveMultiplayer();
            }
        });
    }

    private void connectMultiplayer() {
        if (connectionAttempt != null || multiplayerConnection != null) {
            return;
        }
        loadMenuPanel.showMultiplayerStatus("Connecting to server\u2026", false);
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

            if (connectionAttempt != attempt) {
                connection.closeConnection(WebSocket.NORMAL_CLOSURE, "Left the save menu");
                return;
            }

            multiplayerConnection = connection;
            loadMenuPanel.showMultiplayerStatus("Connected to server.", false);
        } catch (InterruptedException | ExecutionException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            if (connectionAttempt == attempt) {
                LOGGER.log(System.Logger.Level.WARNING,
                        "Could not connect to the multiplayer server", exception);
                loadMenuPanel.showMultiplayerStatus("Could not connect to the server.", true);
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
            connection.closeConnection(WebSocket.NORMAL_CLOSURE, "Left the save menu");
        }
        loadMenuPanel.showMultiplayerStatus("", true);
    }

    public JPanel panelFor(ScreenId screen) {
        return switch (screen) {
            case TITLE -> startMenuPanel;
            case SAVES -> loadMenuPanel;
            case NEW_WORLD -> newWorldPanel;
            case SETTINGS -> settingMenuPanel;
            case GAME -> gamePanel;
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
        panel.addKeyListener(input);
        panel.setFocusable(true);
        panel.setFocusTraversalKeysEnabled(false);
        World world = new World(saveStorage, new TextureFactory());
        GameRenderer renderer = new GameRenderer(new GameView(panel, audio),
                GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT);
        GameController controller = new GameController(world, renderer, input, () -> {
            renderer.stop();
            sessionActive = false;
            navigation.requestScreen(ScreenId.SAVES);
        });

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
                    gamePanel = panel;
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

}
