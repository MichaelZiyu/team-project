package game;

import common.InitializeGameData;
import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.World;

/**
 * Generates a new sample world for tests: two players in a world of a fixed seed. Tests that need
 * a save make one of these afresh, so they never depend on a save file someone may have played
 * since; only tests of loading old saves read a stored one.
 */
public final class WorldGenerator {

    /** The name a generated world is saved under. */
    public static final String SAMPLE = "sampleworld";

    /** The seed every generated world is made from. */
    public static final long SEED = 100L;

    private WorldGenerator() {
    }

    /**
     * Generates a new world kept in the given storage, not yet saved.
     *
     * @param storage where the world is saved and loaded
     * @return the world, with its own player and a second one, "player2"
     */
    public static World generate(GameStorage storage) {
        World world = new World(storage, new TextureFactory());
        world.initialize(new InitializeGameData(false, "", SEED, "samplePlayer"));
        world.addPlayer("player2");
        return world;
    }

    /**
     * Generates a new world and saves it in the given storage as {@link #SAMPLE}.
     *
     * @param storage where to save it
     * @return the world
     */
    public static World generateAndSave(GameStorage storage) {
        World world = generate(storage);
        storage.saveGame(SAMPLE, world);
        return world;
    }
}
