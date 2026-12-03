package game.interactor.inputBoundaries;

import game.interactor.inputData.WorldState;

/**
 * synchronize world states with the server
 */
public interface GameSynchronizationBoundary {

    /**
     * synchronizes game state with server, including aligning entity position,
     * player registry, entity status
     */
    void synchronize(WorldState state);

    /**
     * Returns what this computer tells the others: its own player's state.
     *
     * @return the local player's position and animation, by ID
     */
    WorldState getLocalState();

    /**
     * Returns the world's time of day and weather, as "timeOfDay,WEATHER",
     * for a host to send its visitors.
     *
     * @return the sky, such as "0.5,RAIN"
     */
    String getSky();

    /**
     * Follows a host's time of day and weather. Anything that is not a sky
     * changes nothing.
     *
     * @param sky as {@link #getSky} writes it
     */
    void applySky(String sky);

    /**
     * Returns the seed the world is built from, for others to build it too.
     *
     * @return the seed
     */
    long getSeed();

    /**
     * Returns the state of every player in the world, this computer's and
     * the others', in the same format as {@link #getLocalState}.
     *
     * @return each player's position and animation, by ID
     */
    WorldState getWorldState();
}
