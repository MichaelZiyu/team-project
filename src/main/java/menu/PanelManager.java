package menu;

import common.InputBuffer;
import game.controller.GameController;
import game.data.GamePersistenceBoundary;
import game.data.TextureFactory;
import game.gameOutput.GameRenderer;
import game.interactor.World;
import game.settings.GameSettings;
import menu.inputData.InitializeGameData;
import menu.interface_adapter.navigation.NavigationViewModel;
import menu.interface_adapter.navigation.ScreenId;
import menu.interface_adapter.save_list.SaveListViewModel;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

import menu.view.SaveMenuPanel;
import menu.view.SettingsMenuPanel;
import menu.view.StartMenuPanel;

/**
 * Assembles the Swing panels and maps screen IDs to them.
 * The Load action initializes and starts the selected world.
 */

public class PanelManager {

    private final JPanel startMenuPanel;
    private final JPanel settingMenuPanel;
    private final SaveMenuPanel loadMenuPanel;
    private final JPanel newWorldPanel;
    private GamePanel gamePanel = new GamePanel();
    private final GameAudio audio = new GameAudio();
    private boolean sessionActive;
    private final NavigationViewModel navigation;

    public PanelManager(
            StartMenuPanel startMenuPanel, SettingsMenuPanel settingsMenuPanel,
            SaveListViewModel saveList, GamePersistenceBoundary saveStorage, NavigationViewModel navigation) {
        this.startMenuPanel = startMenuPanel;
        this.settingMenuPanel = settingsMenuPanel;
        this.navigation = navigation;
        Runnable onBack = () -> navigation.requestScreen(ScreenId.TITLE);
        this.newWorldPanel = createNewWorldPanel(onBack);
        this.loadMenuPanel = new SaveMenuPanel(
                saveList,
                selectionKey -> loadGame(saveStorage, selectionKey),
                onBack);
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
