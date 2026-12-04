package game.data;

import game.interactor.World;
import game.interactor.gameModel.inventorysystem.Inventory;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Handles loading and saving serialized game worlds.
 *
 * Save files are stored in src/main/resources/saves
 * with the .dat extension.
 */
public class GameStorage implements GamePersistenceBoundary {
    private static final long serialVersionUID = 1L;

    private static final Path SAVE_DIRECTORY =
            Path.of("src", "main", "resources", "saves");

    /** The folder saves are kept in; a string, as a path cannot be serialized. */
    private final String saveDirectory;

    /** Keeps saves in the game's save folder, src/main/resources/saves. */
    public GameStorage() {
        this(SAVE_DIRECTORY);
    }

    /**
     * Keeps saves in a folder of the caller's choosing.
     *
     * @param saveDirectory the folder
     */
    public GameStorage(Path saveDirectory) {
        this.saveDirectory = saveDirectory.toString();
    }

    /**
     * Loads a serialized world from a local save file.
     *
     * @param filename the save name without the .dat extension
     * @return the deserialized world
     */
    @Override
    public World loadGame(String filename) {
        Path path = Path.of(saveDirectory).resolve(filename + ".dat");

        try (ObjectInputStream input = new SaveInputStream(
                Files.newInputStream(path))) {

            return (World) input.readObject();

        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException(
                    "Failed to load world: " + filename, e);
        }
    }

    /** Reads saves, including those made before a class moved to another package. */
    private static final class SaveInputStream extends ObjectInputStream {
        private static final String OLD_INVENTORY = "game.interactor.gameModel.Inventory";

        SaveInputStream(InputStream input) throws IOException {
            super(input);
        }

        @Override
        protected Class<?> resolveClass(ObjectStreamClass saved)
                throws IOException, ClassNotFoundException {
            return saved.getName().equals(OLD_INVENTORY)
                    ? Inventory.class
                    : super.resolveClass(saved);
        }
    }

    /**
     * Saves the specified world to a local save file.
     * Creates the save directory if it does not exist.
     * Overwrites an existing save with the same name.
     *
     * @param filename the save name without the .dat extension
     * @param world the world to serialize
     */
    @Override
    public void saveGame(String filename, World world) {
        Path path = Path.of(saveDirectory).resolve(filename + ".dat");

        try {
            Files.createDirectories(path.getParent());

            try (ObjectOutputStream output = new ObjectOutputStream(
                    Files.newOutputStream(path))) {

                output.writeObject(world);
            }

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to save world: " + filename, e);
        }
    }
}