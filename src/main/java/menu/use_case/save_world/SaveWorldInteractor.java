package menu.use_case.save_world;

import game.data.GamePersistenceBoundary;
import game.interactor.World;
import java.util.List;
import menu.use_case.browse_saves.SaveCatalog;
import menu.use_case.save.SaveSummary;

/** Saves a world under its name, then presents the saves there are. */
public final class SaveWorldInteractor implements SaveWorldInputBoundary {

  private final GamePersistenceBoundary storage;
  private final SaveCatalog catalog;
  private final SaveWorldOutputBoundary output;

  /**
   * Creates the interactor.
   *
   * @param storage writes worlds
   * @param catalog lists the saves afterwards
   * @param output told what happened
   */
  public SaveWorldInteractor(
      GamePersistenceBoundary storage, SaveCatalog catalog, SaveWorldOutputBoundary output) {
    this.storage = storage;
    this.catalog = catalog;
    this.output = output;
  }

  @Override
  public void execute(String name, World world) {
    try {
      storage.saveGame(name, world);
    } catch (RuntimeException failure) {
      output.present(new SaveWorldOutputData.Failed());
      return;
    }
    List<SaveSummary> saves;
    try {
      saves = catalog.listSaves();
    } catch (SaveCatalog.ReadFailure failure) {
      saves = List.of();
    }
    output.present(new SaveWorldOutputData.Saved(saves));
  }
}
