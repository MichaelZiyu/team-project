package game.controller;

import game.interactor.outputdata.TravelOffer;
import game.interactor.outputdata.WorldAtlas;

/** Where the outer application shows the player maps of the world. Called on Swing's thread. */
public interface WorldMapScreens {

  /** Shows no maps: closes each one at once. */
  WorldMapScreens NONE = new WorldMapScreens() {
    @Override
    public void showMap(WorldAtlas atlas) {
      atlas.close();
    }

    @Override
    public void offerTravel(TravelOffer offer) {
      offer.atlas().close();
    }
  };

  /**
   * Shows a map to look at, which is closed once the player is done with it.
   *
   * @param atlas the map
   */
  void showMap(WorldAtlas atlas);

  /**
   * Offers the player to travel from a save point, on a map which is closed once they are done.
   *
   * @param offer the save point they travel from, and the map
   */
  void offerTravel(TravelOffer offer);
}
