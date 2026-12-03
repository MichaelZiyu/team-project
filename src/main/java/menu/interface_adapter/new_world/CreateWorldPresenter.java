package menu.interface_adapter.new_world;

import java.util.function.BiConsumer;
import menu.use_case.create_world.CreateWorldOutputBoundary;
import menu.use_case.create_world.CreateWorldOutputData;

/** Starts a world once its name and seed are chosen, or says why it cannot be made. */
public final class CreateWorldPresenter implements CreateWorldOutputBoundary {

  private final NewWorldViewModel screen;
  private final BiConsumer<String, Long> startNewWorld;

  /**
   * Creates the presenter.
   *
   * @param screen the New World screen's view model
   * @param startNewWorld starts a new world from its name and seed
   */
  public CreateWorldPresenter(NewWorldViewModel screen, BiConsumer<String, Long> startNewWorld) {
    this.screen = screen;
    this.startNewWorld = startNewWorld;
  }

  @Override
  public void present(CreateWorldOutputData result) {
    switch (result) {
      case CreateWorldOutputData.Ready ready -> {
        screen.setMessage("");
        screen.setCreating(true);
        startNewWorld.accept(ready.name(), ready.seed());
      }
      case CreateWorldOutputData.CatalogUnavailable unavailable ->
          screen.setMessage("Could not create the world.");
    }
  }
}
