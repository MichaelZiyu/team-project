import menu.use_case.settings.Settings;
import menu.use_case.settings.Settings.FrameSize;
import common.GameThreads;
import common.file.FileManager;
import common.file.LocalSaveStorage;
import game.data.GameStorage;
import game.serverAccess.ServerAccessBuilder;
import menu.interface_adapter.browse_saves.BrowseSavesController;
import menu.interface_adapter.browse_saves.BrowseSavesPresenter;
import menu.interface_adapter.navigation.NavigationViewModel;
import menu.interface_adapter.navigation.ScreenId;
import menu.interface_adapter.save_list.SaveListViewModel;
import menu.interface_adapter.start_menu.StartMenuViewModel;
import java.awt.Dimension;
import java.util.List;
import javax.swing.SwingUtilities;
import menu.ClickSound;
import menu.PanelManager;
import menu.view.SettingsMenuPanel;
import menu.view.StartMenuPanel;
import menu.WindowManager;
import menu.use_case.settings.SettingsAccess;
import menu.use_case.settings.SettingsInteractor;
import menu.use_case.settings.SettingsInputBoundary;
import menu.PanelStateController;
import menu.use_case.browse_saves.BrowseSavesInteractor;

public class Main {

    /**
     * Where the multiplayer server runs: the teach cluster. Start it there,
     * from the server's folder, with: node server.js 28056
     */
    private static final String MULTIPLAYER_HOST = "teach.cs.utoronto.ca";
    private static final String MULTIPLAYER_PORT = "28056";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::start);
    }

    /**
     * Constructs and connects the save catalog, interactor, presenter,
     * controller, view models, and Swing panels. Supplies the concrete implementations
     * and starts the UI on the Swing event thread.
     */

    private static void start() {
        GameThreads.start();
        // Every button and toggle clicked with the mouse makes a click.
        ClickSound.install();
        LocalSaveStorage saveStorage = new LocalSaveStorage(FileManager.SAVE_DIRECTORY);
        StartMenuViewModel startMenuModel = new StartMenuViewModel();
        SaveListViewModel saveListModel = new SaveListViewModel();
        NavigationViewModel navigation = new NavigationViewModel();

        BrowseSavesPresenter presenter = new BrowseSavesPresenter(startMenuModel, saveListModel, navigation);
        BrowseSavesInteractor interactor = new BrowseSavesInteractor(saveStorage, presenter);
        BrowseSavesController controller = new BrowseSavesController(interactor);

        List<FrameSize> frameSizes = List.of(
                new FrameSize(WindowManager.MIN_FRAME_WIDTH, WindowManager.MIN_FRAME_HEIGHT),
                new FrameSize(WindowManager.MAX_FRAME_WIDTH, WindowManager.MAX_FRAME_HEIGHT));
        WindowManager window = new WindowManager();
        SettingsAccess settingsAccess = new SettingsAccess() {
            @Override
            public Settings read() {
                // The window size chosen in Settings, which full screen keeps for later.
                Dimension windowed = window.windowedSize();
                return new Settings(new FrameSize(windowed.width, windowed.height), window.isFullscreen());
            }

            @Override
            public void apply(Settings requestedSettings) {
                FrameSize frame_size = requestedSettings.frameSize();
                window.setWindowSize(frame_size.width(), frame_size.height());
                window.setFullscreen(requestedSettings.fullscreen());
            }
        };
        SettingsInputBoundary settingsCommands = new SettingsInteractor(settingsAccess, frameSizes);
        SettingsMenuPanel settingMenu = new SettingsMenuPanel(
                settingsCommands, frameSizes,
                () -> navigation.requestScreen(ScreenId.SETTINGS),
                () -> navigation.requestScreen(ScreenId.TITLE));

        StartMenuPanel startMenu = new StartMenuPanel(
                startMenuModel,
                () -> navigation.requestScreen(ScreenId.MULTIPLAYER),
                controller::browseSaves,
                settingMenu::openSettings,
                window::requestClose);
        PanelManager panels = new PanelManager(
                startMenu, settingMenu, saveListModel, new GameStorage(), navigation,
                () -> new ServerAccessBuilder().build(MULTIPLAYER_HOST, MULTIPLAYER_PORT),
                saveStorage, saveStorage);
        PanelStateController.setGameExitHandler(() -> navigation.requestScreen(ScreenId.SAVES));
        navigation.addScreenListener(screen -> window.setWindow(panels.panelFor(screen)));
        window.open();
    }
}

/**
 * a list of configurable constants(updated 11/1):
 * WindowManager.FRAME_WIDTH
 * WindowManager.FRAME_HEIGHT
 * GameController.FRAME_TIME
 */


