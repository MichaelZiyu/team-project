package menu.interface_adapter.save_world;

import menu.interface_adapter.save_list.SaveListViewModel;
import menu.interface_adapter.save_list.SaveOptions;
import menu.use_case.save_world.SaveWorldOutputBoundary;
import menu.use_case.save_world.SaveWorldOutputData;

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
