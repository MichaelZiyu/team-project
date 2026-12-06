package menu;

import game.TestStorage;
import game.WorldGenerator;
import game.data.GameStorage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import menu.dataaccess.LocalSaveStorage;

/** A save folder of a test's own, so tests never write the game's real saves. */
final class TestSaves {

  final Path folder;
  final GameStorage storage;
  final LocalSaveStorage catalog;

  private TestSaves(Path folder) {
    this.folder = folder;
    this.storage = new TestStorage(folder);
    this.catalog = new LocalSaveStorage(folder);
  }

  /** An empty save folder inside {@code root}. */
  static TestSaves empty(Path root) throws IOException {
    return new TestSaves(Files.createDirectories(root.resolve("saves")));
  }

  /**
   * A save folder inside {@code root} holding a newly generated world,
   * {@link WorldGenerator#SAMPLE}.
   */
  static TestSaves withSampleWorld(Path root) throws IOException {
    TestSaves saves = empty(root);
    WorldGenerator.generateAndSave(saves.storage);
    return saves;
  }

  /** Makes the menus over this folder, with no multiplayer server. */
  PanelManager panels(menu.interfaceadapter.savelist.SaveListViewModel list,
      menu.interfaceadapter.navigation.NavigationViewModel navigation) {
    return new PanelManager(null, null, list, storage, navigation,
        () -> {
          throw new AssertionError("Unexpected connection");
        },
        catalog, catalog);
  }
}
