package menu;

import file.LocalSaveStorage;
import game.interactor.World;
import game.serverAccess.ServerInputBoundary;
import menu.interface_adapter.navigation.NavigationViewModel;
import menu.interface_adapter.navigation.ScreenId;
import menu.interface_adapter.save_list.SaveListViewModel;
import java.io.IOException;
import java.net.http.WebSocket;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import javax.swing.*;

import menu.view.SaveMenuPanel;
import menu.view.SettingsMenuPanel;
import menu.view.StartMenuPanel;
import menu.use_case.save.SaveId;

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
    private final JPanel gamePanel = createGamePanel();
    private final NavigationViewModel navigation;
    private final Supplier<ServerInputBoundary> connectToServer;
    private SwingWorker<ServerInputBoundary, Void> connectionAttempt;
    private ServerInputBoundary multiplayerConnection;

    public PanelManager(
            StartMenuPanel startMenuPanel, SettingsMenuPanel settingsMenuPanel,
            SaveListViewModel saveList, LocalSaveStorage saveStorage, NavigationViewModel navigation,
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
        loadMenuPanel.showMultiplayerStatus("Connecting to server…", false);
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

    private void loadGame(LocalSaveStorage saveStorage, String selectionKey) {
        try {
            World world = saveStorage.loadSave(new SaveId(selectionKey));
            // TODO: Fix loadGame wiring
            // GameController.initializeGame(world, gamePanel);
            navigation.requestScreen(ScreenId.GAME);
            // GameController.start();
        } catch (IOException | RuntimeException exception) {
            navigation.requestScreen(ScreenId.SAVES);
            LOGGER.log(System.Logger.Level.WARNING, "Could not load the selected world", exception);
            JOptionPane.showMessageDialog(loadMenuPanel, "Could not load the selected world.",
                    "Load failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static JPanel createNewWorldPanel(Runnable onBack) {
        JPanel panel = new JPanel();
        JButton back = new JButton("Back");
        back.addActionListener(event -> onBack.run());
        panel.add(new JLabel("No saved worlds found."));
        panel.add(back);
        return panel;
    }

    private static JPanel createGamePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(null);
        return panel;
    }
}
