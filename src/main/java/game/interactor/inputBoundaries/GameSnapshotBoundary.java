package game.interactor.inputBoundaries;

import game.interactor.outputData.RenderableData;

/**
 * provide a method to create a snapshot for renderer
 */
public interface GameSnapshotBoundary {

    /** Captures rendering data. Published lists and images must remain stable during rendering. */
    public RenderableData getSnapshot();
}
