package menu.interfaceadapter.deleteworld;

import menu.interfaceadapter.savelist.SaveListViewModel;
import menu.interfaceadapter.savelist.SaveOptions;
import menu.usecase.deleteworld.DeleteWorldOutputBoundary;
import menu.usecase.deleteworld.DeleteWorldOutputData;

/** Shows the saves left after a delete, or that it failed. */
public final class DeleteWorldPresenter implements DeleteWorldOutputBoundary {

  private final SaveListViewModel list;

  /**
   * Creates the presenter.
   *
   * @param list the Load World screen's view model
   */
  public DeleteWorldPresenter(SaveListViewModel list) {
    this.list = list;
  }

  @Override
  public void present(DeleteWorldOutputData result) {
    switch (result) {
      case DeleteWorldOutputData.Deleted deleted -> {
        list.setOptions(SaveOptions.of(deleted.saves()));
        list.setMessage("");
      }
      case DeleteWorldOutputData.Failed failed -> list.setMessage("Could not delete that world.");
    }
  }
}
