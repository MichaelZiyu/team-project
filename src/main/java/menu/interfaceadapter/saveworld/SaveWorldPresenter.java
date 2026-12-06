package menu.interfaceadapter.saveworld;

import menu.interfaceadapter.savelist.SaveListViewModel;
import menu.interfaceadapter.savelist.SaveOptions;
import menu.usecase.saveworld.SaveWorldOutputBoundary;
import menu.usecase.saveworld.SaveWorldOutputData;

/** Lists the saves after a save, or says it failed, on the Load World screen. */
public final class SaveWorldPresenter implements SaveWorldOutputBoundary {

  private final SaveListViewModel list;

  /**
   * Creates the presenter.
   *
   * @param list the Load World screen's view model
   */
  public SaveWorldPresenter(SaveListViewModel list) {
    this.list = list;
  }

  @Override
  public void present(SaveWorldOutputData result) {
    switch (result) {
      case SaveWorldOutputData.Saved saved -> {
        list.setOptions(SaveOptions.of(saved.saves()));
        list.setMessage("");
      }
      case SaveWorldOutputData.Failed failed -> list.setMessage("Could not save the world.");
    }
  }
}
