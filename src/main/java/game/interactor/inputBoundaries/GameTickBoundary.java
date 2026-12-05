package game.interactor.inputBoundaries;

/** Port for advancing the simulation by one tick. */
public interface GameTickBoundary {

    /** Advances the simulation once. The caller controls the tick rate. */
    void tick();

    /**
     * Carries out what was asked of the world from other threads (such as a time of day from the
     * debug menu), without time passing. A tick does this first; while the game stands still,
     * it is all that happens.
     */
    void applyRequests();
}
