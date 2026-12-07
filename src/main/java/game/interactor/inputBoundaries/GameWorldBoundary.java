package game.interactor.inputboundaries;

/** Combined world operations required by the controller, including initialization and lifecycle. */
public interface GameWorldBoundary extends GameCommandBoundary,
        GameSnapshotBoundary,
        GameSynchronizationBoundary,
        GameTickBoundary,
        InitializeWorldBoundary,
        GameLifeCycleBooundary,
        WorldMapBoundary {
}
