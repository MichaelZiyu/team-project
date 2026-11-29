package game.interactor.inputBoundaries;

/** Port for advancing the simulation by one tick. */
public interface GameTickBoundary {

    /** Advances the simulation once. The caller controls the tick rate. */
    void tick();
}
