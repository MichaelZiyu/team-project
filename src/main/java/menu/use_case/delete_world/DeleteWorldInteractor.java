package menu.use_case.delete_world;

import menu.use_case.browse_saves.SaveCatalog;
import menu.use_case.save.SaveId;

/** Deletes a world's save, then presents the saves left. */
public final class DeleteWorldInteractor implements DeleteWorldInputBoundary {

  private final SaveDeleter deleter;
  private final SaveCatalog catalog;
  private final DeleteWorldOutputBoundary output;

  /**
   * Creates the interactor.
   *
   * @param deleter removes saves
   * @param catalog lists the saves left
   * @param output told what happened
   */
  public DeleteWorldInteractor(
      SaveDeleter deleter, SaveCatalog catalog, DeleteWorldOutputBoundary output) {
    this.deleter = deleter;
    this.catalog = catalog;
    this.output = output;
  }

  @Override
  public void execute(SaveId id) {
    DeleteWorldOutputData result;
    try {
      deleter.delete(id);
      result = new DeleteWorldOutputData.Deleted(catalog.listSaves());
    } catch (SaveDeleter.DeleteFailure | SaveCatalog.ReadFailure failure) {
      result = new DeleteWorldOutputData.Failed();
    }
    output.present(result);
  }
}
