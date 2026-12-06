package game.gameoutput;

import game.interactor.outputdata.RenderableData;

/**
 * Game renderer boundary that provides method to update the render data.
 * For more information of rendering please see GameRenderer.
 */
public interface GameRendererBoundary {

  /**
   * Hands over the latest frame of the game to be drawn.
   *
   * @param snapshot what to draw
   */
  void submitSnapshot(RenderableData snapshot);
}
