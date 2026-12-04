package game.interactor.inputBoundaries;

import game.interactor.inputData.WorldState;

/**
 * synchronize world states with the server
 */
public interface GameSynchronizationBoundary {

    /**
     * synchronizes game state with server, including aligning entity position,
     * which entities there are, entity status, and carries out the state's commands
     */
    void synchronize(WorldState state);

    /**
     * Returns what this computer tells the others: its own player's state,
     * and commands for what attacks did in the last tick.
     *
     * @return the local player's state, by ID, and the commands
     */
    WorldState getLocalState();

    /**
     * Returns the state of every mob, for a host to send its visitors.
     *
     * @return each mob's state, by ID
     */
    WorldState getMobs();

    /**
     * Sets whether this is someone else's world, whose host decides about its mobs.
     *
     * @param visiting false for a world of one's own, hosted or not
     */
    void setVisiting(boolean visiting);

    /**
     * Sets what the server calls the local player, which is shown above them.
     *
     * @param serverId the ID; null while not in multiplayer
     */
    void setServerId(String serverId);

    /**
     * Returns the world's time of day, weather and lightning, for a host to
     * send its visitors, as
     * "timeOfDay,WEATHER,strikes,secondsUntilStrike,strikeSeed,upcomingSeed".
     *
     * @return the sky, such as "0.5,THUNDERSTORM,3,4.2,-81,57"
     */
    String getSky();

    /**
     * Follows a host's time of day, weather and lightning: from then on the
     * world's lightning strikes when the host's does, with the same flash.
     * A sky of only "timeOfDay,WEATHER" leaves the lightning alone; anything
     * that is not a sky changes nothing.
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
     * Returns the state of everyone in the world, whichever computer decides
     * about them, in the same format as {@link #getLocalState}.
     *
     * @return each entity's state, by ID
     */
    WorldState getWorldState();
}
