package game.data;

import game.interactor.World;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Handles loading and saving serialized game worlds.
 *
 * <p>Save files are stored in src/main/resources/saves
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
    // The package's name before it was renamed to game.interactor.gamemodel.
    private static final String MODEL = "game.interactor.gameModel.";

    /** What moved classes' names used to start with, and what they start with now. */
    private static final Map<String, String> MOVED = Map.of(
        MODEL + "Inventory", MODEL + "systems.inventorysystem.Inventory",
        MODEL + "inventorysystem.", MODEL + "systems.inventorysystem.",
        MODEL + "entities.Mob", MODEL + "entities.robots.Mob",
        MODEL + "entities.Zombie", MODEL + "entities.robots.Zombie",
        MODEL + "entities.Creeper", MODEL + "entities.robots.Creeper");

    /**
     * Packages renamed to Google style's all-lowercase names, and classes renamed, in the order
     * they are applied: each pair is the part of a class's name that was saved, and what it is
     * now.
     */
    private static final String[][] RENAMED = {
      {MODEL, "game.interactor.gamemodel."},
      {".gamemodel.entityStates.", ".gamemodel.entitystates."},
      {".gamemodel.systems.systemBoundaries.", ".gamemodel.systems.systemboundaries."},
      {"game.interactor.dataAccess.", "game.interactor.dataaccess."},
      {"game.interactor.inputBoundaries.", "game.interactor.inputboundaries."},
      {"game.interactor.inputData.", "game.interactor.inputdata."},
      {"game.interactor.outputBoundaries.", "game.interactor.outputboundaries."},
      {"game.interactor.outputData.", "game.interactor.outputdata."},
      {"game.gameOutput.", "game.gameoutput."},
      {"game.serverAccess.", "game.serveraccess."},
      // Renamed once it showed charging too.
      {".gamemodel.scene.CooldownBars", ".gamemodel.scene.WeaponBars"},
    };

    SaveInputStream(InputStream input) throws IOException {
      super(input);
    }

    @Override
    protected Class<?> resolveClass(ObjectStreamClass saved)
        throws IOException, ClassNotFoundException {
      String saveName = saved.getName();
      String name = saveName;
      for (Map.Entry<String, String> move : MOVED.entrySet()) {
        // An array's name has its elements' class in the middle.
        if (name.contains(move.getKey())) {
          name = name.replace(move.getKey(), move.getValue());
          break;
        }
      }
      for (String[] rename : RENAMED) {
        name = name.replace(rename[0], rename[1]);
      }
      if (!name.equals(saveName)) {
        return Class.forName(name);
      }
      return super.resolveClass(saved);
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