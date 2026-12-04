package game.interactor.inputBoundaries;

/** Tells the game loop whether the world has ended, or its player died. */
public interface GameLifeCycleBooundary {

    /** Returns true when the game loop should terminate. */
    boolean isEnd();

    /** Returns whether the local player has no hp left. */
    boolean isPlayerDead();
}
