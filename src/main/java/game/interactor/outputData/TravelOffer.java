package game.interactor.outputdata;

import java.util.Objects;

/**
 * What a player is offered as they use a save point they lit again: the map, to travel from that
 * save point to any lit one.
 *
 * @param atlas the map
 * @param from the save point they use, and travel from
 */
public record TravelOffer(WorldAtlas atlas, MapObject.SavePointObject from) {

  /** Checks that both are there. */
  public TravelOffer {
    Objects.requireNonNull(atlas);
    Objects.requireNonNull(from);
  }
}
