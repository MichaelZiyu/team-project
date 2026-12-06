package menu.interfaceadapter.browsesaves;

import java.util.List;
import menu.interfaceadapter.navigation.NavigationViewModel;
import menu.interfaceadapter.navigation.ScreenId;
import menu.interfaceadapter.savelist.SaveListViewModel;
import menu.interfaceadapter.savelist.SaveOptions;
import menu.interfaceadapter.startmenu.StartMenuViewModel;
import menu.usecase.browsesaves.BrowseSavesOutputBoundary;
import menu.usecase.browsesaves.BrowseSavesOutputData;
import menu.usecase.save.SaveSummary;

/**
 * Interface-adapter presenter for Browse Saves.
 * It implements {@code BrowseSavesOutputBoundary} and converts application
 * results into title messages, save-list options, and navigation requests.
 * It writes to the start-menu, save-list, and navigation view models.
 */

public final class BrowseSavesPresenter implements BrowseSavesOutputBoundary {
  private final StartMenuViewModel startMenu;
  private final SaveListViewModel saveList;
  private final NavigationViewModel navigation;

  /**
   * Creates the presenter.
   *
   * @param startMenu shows messages on the title screen
   * @param saveList shows the saves
   * @param navigation changes the screen
   */
  public BrowseSavesPresenter(
      StartMenuViewModel startMenu, SaveListViewModel saveList, NavigationViewModel navigation) {
    this.startMenu = startMenu;
    this.saveList = saveList;
    this.navigation = navigation;
  }

  @Override
  public void present(BrowseSavesOutputData result) {
    switch (result) {
      case BrowseSavesOutputData.Success success -> showPlayOptions(success.saves());
      case BrowseSavesOutputData.CatalogUnavailable unavailable ->
          startMenu.setMessage("Could not read saved worlds.");
    }
  }

  private void showPlayOptions(List<SaveSummary> saves) {
    startMenu.setMessage("");
    saveList.setOptions(SaveOptions.of(saves));
    navigation.requestScreen(saves.isEmpty() ? ScreenId.NEW_WORLD : ScreenId.SAVES);
  }
}
