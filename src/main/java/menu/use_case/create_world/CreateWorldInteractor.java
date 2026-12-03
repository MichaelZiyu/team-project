package menu.use_case.create_world;

import java.util.List;
import java.util.function.LongSupplier;
import menu.use_case.browse_saves.SaveCatalog;

/**
 * Chooses a new world's name and seed: the typed name, cleaned and numbered so no save shares
 * it, and the typed seed, or a random one.
 */
public final class CreateWorldInteractor implements CreateWorldInputBoundary {

  private final SaveCatalog catalog;
  private final LongSupplier randomSeeds;
  private final CreateWorldOutputBoundary output;

  /**
   * Creates the interactor.
   *
   * @param catalog the saves there are, whose names are taken
   * @param randomSeeds gives a seed when none is typed
   * @param output told what was decided
   */
  public CreateWorldInteractor(
      SaveCatalog catalog, LongSupplier randomSeeds, CreateWorldOutputBoundary output) {
    this.catalog = catalog;
    this.randomSeeds = randomSeeds;
    this.output = output;
  }

  @Override
  public void execute(CreateWorldInputData input) {
    List<String> taken;
    try {
      taken = catalog.listSaves().stream().map(save -> save.id().value()).toList();
    } catch (SaveCatalog.ReadFailure failure) {
      output.present(new CreateWorldOutputData.CatalogUnavailable());
      return;
    }
    String name = WorldNames.firstFree(WorldNames.clean(input.name()), taken);
    long seed = Seeds.parse(input.seed(), randomSeeds);
    output.present(new CreateWorldOutputData.Ready(name, seed));
  }
}
