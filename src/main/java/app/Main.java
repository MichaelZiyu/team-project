package app;

import common.GameThreads;
import game.data.GameStorage;
import game.serveraccess.ServerAccessBuilder;
import java.awt.Dimension;
import java.util.List;
import javax.swing.SwingUtilities;
import menu.ClickSound;
import menu.PanelManager;
import menu.WindowManager;
import menu.dataaccess.LocalSaveStorage;
import menu.interfaceadapter.browsesaves.BrowseSavesController;
import menu.interfaceadapter.browsesaves.BrowseSavesPresenter;
import menu.interfaceadapter.navigation.NavigationViewModel;
import menu.interfaceadapter.navigation.ScreenId;
import menu.interfaceadapter.savelist.SaveListViewModel;
import menu.interfaceadapter.startmenu.StartMenuViewModel;
import menu.usecase.browsesaves.BrowseSavesInteractor;
import menu.usecase.settings.Settings;
import menu.usecase.settings.Settings.FrameSize;
import menu.usecase.settings.SettingsAccess;
import menu.usecase.settings.SettingsInputBoundary;
import menu.usecase.settings.SettingsInteractor;
import menu.view.SettingsMenuPanel;
import menu.view.StartMenuPanel;

/** Starts the game: builds the menus and opens the window. */
public class Main {

  /**
   * Where the multiplayer server runs: the teach cluster. Start it there,
   * from the server's folder, with: node server.js 28056
   */
  private static final String MULTIPLAYER_HOST = "teach.cs.utoronto.ca";
  private static final String MULTIPLAYER_PORT = "28056";

  /**
   * Starts the game on the Swing event thread.
   *
   * @param args not used
   */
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
    LocalSaveStorage saveStorage = new LocalSaveStorage(LocalSaveStorage.SAVE_DIRECTORY);
    StartMenuViewModel startMenuModel = new StartMenuViewModel();
    SaveListViewModel saveListModel = new SaveListViewModel();
    NavigationViewModel navigation = new NavigationViewModel();

    BrowseSavesPresenter presenter = new BrowseSavesPresenter(startMenuModel, saveListModel,
        navigation);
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
        FrameSize frameSize = requestedSettings.frameSize();
        window.setWindowSize(frameSize.width(), frameSize.height());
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
    navigation.addScreenListener(screen -> window.setWindow(panels.panelFor(screen)));
    window.open();
  }
}

/*
 * a list of configurable constants(updated 11/1):
 * WindowManager.FRAME_WIDTH
 * WindowManager.FRAME_HEIGHT
 * GameController.FRAME_TIME
 */


