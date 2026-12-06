package game.interactor.inputboundaries;

import game.interactor.outputdata.RenderableData;

/**
 * Provide a method to create a snapshot for renderer.
 */
public interface GameSnapshotBoundary {

  /** Captures rendering data. Published lists and images must remain stable during rendering. */
  public RenderableData getSnapshot();
}
