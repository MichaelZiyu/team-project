package game.interactor.inputboundaries;

import game.interactor.outputdata.TravelOffer;
import game.interactor.outputdata.WorldAtlas;

/** Opens maps of the world for the local player: to look at, or to travel between save points. */
public interface WorldMapBoundary {

  /**
   * Returns what the local player is offered, if they asked to travel from a save point since
   * this was last asked, and forgets the asking. Whoever takes it closes its map once done.
   *
   * @return the offer, or null if they did not ask
   */
  TravelOffer takeTravelOffer();

  /**
   * Opens a map of the world around the local player. Whoever opens it closes it once done.
   *
   * @return the map, or null if there is no world yet
   */
  WorldAtlas openAtlas();
}
