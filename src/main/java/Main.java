import game.controller.GameController;
import game.controller.GameControllerBoundary;
import game.gameOutput.GameRenderer;
import game.interactor.World;
import menu.GameSettings;
import menu.GameSettings.FrameSize;
import file.FileManager;
import file.LocalSaveStorage;
import menu.interface_adapter.browse_saves.BrowseSavesController;
import menu.interface_adapter.browse_saves.BrowseSavesPresenter;
import menu.interface_adapter.navigation.NavigationViewModel;
import menu.interface_adapter.navigation.ScreenId;
import menu.interface_adapter.save_list.SaveListViewModel;
import menu.interface_adapter.start_menu.StartMenuViewModel;
import java.util.List;
import javax.swing.SwingUtilities;
import menu.PanelManager;
import menu.view.SettingMenuPanel;
import menu.view.StartMenuPanel;
import menu.WindowManager;
import menu.GameSettingsAccess;
import menu.SettingsInteractor;
import menu.UICommandBoundary;
import menu.PanelStateController;
import menu.use_case.browse_saves.BrowseSavesInteractor;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::start);
    }

    /**
     * Constructs and connects the save catalog, interactor, presenter,
     * controller, view models, and Swing panels. Supplies the concrete implementations
     * and starts the UI on the Swing event thread.
     */

    private static void start() {
        LocalSaveStorage saveStorage = new LocalSaveStorage(FileManager.SAVE_DIRECTORY);
        StartMenuViewModel startMenuModel = new StartMenuViewModel();
        SaveListViewModel saveListModel = new SaveListViewModel();
        NavigationViewModel navigation = new NavigationViewModel();

        World world = new World();
        GameRenderer renderer = new GameRenderer();

        GameControllerBoundary gameController = new GameController(
                world,          // GameCommandBoundary
                world,          // GameSynchronizationBoundary
                world,          // GameTickBoundary
                renderer,       // GameRendererBoundary
                world,          // GameSnapshotBoundary
                world,          // InitializeWorldBoundary
                world::hasEnded,
                () -> navigation.requestScreen(ScreenId.SAVES)
        );

        BrowseSavesPresenter presenter = new BrowseSavesPresenter(startMenuModel, saveListModel, navigation);
        BrowseSavesInteractor interactor = new BrowseSavesInteractor(saveStorage, presenter);
        BrowseSavesController controller = new BrowseSavesController(interactor);

        List<FrameSize> frameSizes = List.of(
                new FrameSize(WindowManager.MIN_FRAME_WIDTH, WindowManager.MIN_FRAME_HEIGHT),
                new FrameSize(WindowManager.MAX_FRAME_WIDTH, WindowManager.MAX_FRAME_HEIGHT));
        WindowManager window = new WindowManager();
        GameSettingsAccess settingsAccess = new GameSettingsAccess() {
            @Override
            public GameSettings read() {
                return new GameSettings(new FrameSize(WindowManager.FRAME_WIDTH, WindowManager.FRAME_HEIGHT));
            }

            @Override
            public void apply(GameSettings requestedSettings) {
                FrameSize frame_size = requestedSettings.frameSize();
                window.setWindowSize(frame_size.width(), frame_size.height());
            }
        };
        UICommandBoundary settingsCommands = new SettingsInteractor(settingsAccess, frameSizes);
        SettingMenuPanel settingMenu = new SettingMenuPanel(
                settingsCommands, frameSizes,
                () -> navigation.requestScreen(ScreenId.SETTINGS),
                () -> navigation.requestScreen(ScreenId.TITLE));

        StartMenuPanel startMenu = new StartMenuPanel(
                startMenuModel,
                controller::browseSaves,
                settingMenu::openSettings,
                window::requestClose);
        PanelManager panels = new PanelManager(startMenu, settingMenu, saveListModel, saveStorage, navigation, gameController);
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


