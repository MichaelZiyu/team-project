package menu.inputData;

/**
 * Contains the data required to initialize a game world.
 *
 * @param load     true to load an existing world, false to generate a new world
 * @param filename the filename of the existing or newly generated world
 * @param seed     the seed used for world generation; ignored when loading
 */
public record InitializeGameData(
        boolean load,
        String filename,
        long seed,
        String playerId
) {
}