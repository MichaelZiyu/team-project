package menu.data_access;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import menu.use_case.browse_saves.SaveCatalog;
import menu.use_case.delete_world.SaveDeleter;
import menu.use_case.save.SaveId;
import menu.use_case.save.SaveSummary;

/**
 * Filesystem gateway that implements the application-owned {@code SaveCatalog}.
 */

public final class LocalSaveStorage implements SaveCatalog, SaveDeleter {
    /** The folder the game keeps its saves in. */
    public static final Path SAVE_DIRECTORY = Path.of("src", "main", "resources", "saves");

    private static final String SAVE_EXTENSION = ".dat";

    private final Path saveDirectory;

    public LocalSaveStorage(Path saveDirectory) {
        this.saveDirectory = saveDirectory.toAbsolutePath().normalize();
    }

    @Override
    public List<SaveSummary> listSaves() throws ReadFailure {
        try (Stream<Path> files = Files.list(saveDirectory)) {
            return files.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(SAVE_EXTENSION)
                            && name.length() > SAVE_EXTENSION.length())
                    .map(name -> name.substring(0, name.length() - SAVE_EXTENSION.length()))
                    .sorted()
                    .map(name -> new SaveSummary(new SaveId(name), name))
                    .toList();
        } catch (NoSuchFileException exception) {
            return List.of();
        } catch (IOException | UncheckedIOException exception) {
            throw new ReadFailure(exception);
        }
    }

    /** Deletes a save for good; only files directly in the save folder can be deleted. */
    @Override
    public void delete(SaveId id) throws DeleteFailure {
        try {
            Files.delete(pathOf(id));
        } catch (IOException exception) {
            throw new DeleteFailure(exception);
        }
    }

    /** Returns a save's file, refusing any ID that would lead outside the save folder. */
    private Path pathOf(SaveId id) throws IOException {
        Path savePath = saveDirectory.resolve(id.value() + SAVE_EXTENSION).normalize();
        if (!saveDirectory.equals(savePath.getParent())) {
            throw new IOException("Invalid save ID");
        }
        return savePath;
    }
}
