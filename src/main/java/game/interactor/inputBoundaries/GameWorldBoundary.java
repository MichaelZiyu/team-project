package game.interactor.inputBoundaries;

public interface GameWorldBoundary extends GameCommandBoundary,
        GameSnapshotBoundary,
        GameSynchronizationBoundary,
        GameTickBoundary,
        InitializeWorldBoundary,
        GameLifeCycleBooundary {
}
