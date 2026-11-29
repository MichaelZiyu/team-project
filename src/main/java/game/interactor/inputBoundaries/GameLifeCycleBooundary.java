package game.interactor.inputBoundaries;

/** Exposes the world termination flag to the game loop. */
public interface GameLifeCycleBooundary {

    /** Returns true when the game loop should terminate. */
    boolean isEnd();
}
