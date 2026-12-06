package game;

import common.InitializeGameData;
import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.World;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Saves for tests: each storage keeps its saves in a new folder of its own, which is gone when the
 * tests end, so a test never reads or overwrites the game's own saves, and no save file has to be
 * kept for tests.
 */
public final class TestStorage extends GameStorage {
    private static final long serialVersionUID = 1L;

    /** The folder; a string, as a path cannot be serialized. */
    private final String folder;

    /** Keeps saves in a new, empty folder of its own. */
    public TestStorage() {
        this(newFolder());
    }

    /**
     * Keeps saves in the given folder, such as a test's own temporary one.
     *
     * @param folder the folder
     */
    public TestStorage(Path folder) {
        super(folder);
        this.folder = folder.toString();
    }

    /** Returns the folder the saves are kept in. */
    public Path folder() {
        return Path.of(folder);
    }

    /**
     * Saves a world and loads it again as a new world, the way the game does.
     *
     * @param name the save's name
     * @param world the world to save
     * @return the world loaded from the save
     */
    public World saveAndLoad(String name, World world) {
        saveGame(name, world);
        World loaded = new World(this, new TextureFactory());
        loaded.initialize(new InitializeGameData(true, name, 0L, null));
        return loaded;
    }

    private static Path newFolder() {
        try {
            Path folder = Files.createTempDirectory("test-saves");
            Runtime.getRuntime().addShutdownHook(new Thread(() -> delete(folder)));
            return folder;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void delete(Path folder) {
        try (Stream<Path> paths = Files.walk(folder)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (IOException e) {
            // Left for the system to clear away with its other temporary files.
        }
    }
}
