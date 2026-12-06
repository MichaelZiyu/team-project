package game.interactor.gameModel.systems.systemBoundaries;

/**
 * Anything that takes part in interactions: it has a body, a name the whole game knows it by,
 * and a side. What else it can do, such as be hurt, it says by the other boundaries it has.
 */
public interface InteractiveEntity extends Collidable {

    /** Returns the ID that names it in the whole game. */
    String getId();

    /** Returns whose side it is on. */
    Team getTeam();

    /**
     * Returns whether this computer decides what happens to it. Another computer decides about
     * its own player, and the host about the mobs.
     */
    boolean isLocal();
}
