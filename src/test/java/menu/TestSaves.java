package menu;

import menu.data_access.LocalSaveStorage;
import game.data.GameStorage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** A save folder of a test's own, so tests never write the game's real saves. */
final class TestSaves {

  final Path folder;
  final GameStorage storage;
  final LocalSaveStorage catalog;

  private TestSaves(Path folder) {
    this.folder = folder;
    this.storage = new GameStorage(folder);
    this.catalog = new LocalSaveStorage(folder);
  }

  /** An empty save folder inside {@code root}. */
  static TestSaves empty(Path root) throws IOException {
    return new TestSaves(Files.createDirectories(root.resolve("saves")));
  }

  /** A save folder inside {@code root} holding a copy of the game's fakeworld save. */
  static TestSaves withFakeworld(Path root) throws IOException {
    TestSaves saves = empty(root);
    Files.copy(Path.of("src", "main", "resources", "saves", "fakeworld.dat"),
        saves.folder.resolve("fakeworld.dat"));
    return saves;
  }

  /** Makes the menus over this folder, with no multiplayer server. */
  PanelManager panels(menu.interface_adapter.save_list.SaveListViewModel list,
      menu.interface_adapter.navigation.NavigationViewModel navigation) {
    return new PanelManager(null, null, list, storage, navigation,
        () -> {
          throw new AssertionError("Unexpected connection");
        },
        catalog, catalog);
  }
}
