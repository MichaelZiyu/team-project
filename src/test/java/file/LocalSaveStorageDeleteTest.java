package file;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import menu.dataaccess.LocalSaveStorage;
import menu.usecase.deleteworld.SaveDeleter;
import menu.usecase.save.SaveId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalSaveStorageDeleteTest {

  @TempDir Path root;

  @Test
  void saveIsDeleted() throws Exception {
    Path saves = Files.createDirectories(root.resolve("saves"));
    Files.writeString(saves.resolve("a.dat"), "x");
    new LocalSaveStorage(saves).delete(new SaveId("a"));
    assertFalse(Files.exists(saves.resolve("a.dat")));
  }

  @Test
  void missingSaveCannotBeDeleted() throws Exception {
    Path saves = Files.createDirectories(root.resolve("saves"));
    assertThrows(SaveDeleter.DeleteFailure.class,
        () -> new LocalSaveStorage(saves).delete(new SaveId("a")));
  }

  @Test
  void nothingOutsideTheSaveFolderIsDeleted() throws Exception {
    Path saves = Files.createDirectories(root.resolve("saves"));
    Files.writeString(root.resolve("x.dat"), "x");
    assertThrows(SaveDeleter.DeleteFailure.class,
        () -> new LocalSaveStorage(saves).delete(new SaveId("../x")));
    assertTrue(Files.exists(root.resolve("x.dat")));
  }
}
