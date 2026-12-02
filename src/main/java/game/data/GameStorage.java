package game.data;

import game.interactor.World;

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

    /**
     * Loads a serialized world from a local save file.
     *
     * @param filename the save name without the .dat extension
     * @return the deserialized world
     */
    @Override
    public World loadGame(String filename) {
        Path path = SAVE_DIRECTORY.resolve(filename + ".dat");

        try (ObjectInputStream input = new ObjectInputStream(
                Files.newInputStream(path))) {

            return (World) input.readObject();

        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException(
                    "Failed to load world: " + filename, e);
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
        Path path = SAVE_DIRECTORY.resolve(filename + ".dat");

        try {
            Files.createDirectories(SAVE_DIRECTORY);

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