package game.interactor.outputdata;

import java.util.List;

/** Something shown on the map that the player can choose: a save point, or a player. */
public sealed interface MapObject permits MapObject.SavePointObject, MapObject.PlayerObject {

  /** Returns where it is on the map, across, in world pixels. */
  double x();

  /** Returns where it is on the map, up, in world pixels. */
  double y();

  /**
   * A save point.
   *
   * @param x the middle of the blocks it covers, across, in world pixels
   * @param y the middle of the blocks it covers, up, in world pixels
   * @param arrivalX where a player who lights it, or travels to it, stands, across
   * @param arrivalY where a player who lights it, or travels to it, stands, up
   * @param lit whether some player lit it: only then may anyone travel to it
   * @param respawning the names of the players who come back to life at it, "You" first
   */
  record SavePointObject(double x, double y, double arrivalX, double arrivalY, boolean lit,
      List<String> respawning) implements MapObject {

    /** Keeps the names as they are. */
    public SavePointObject {
      respawning = List.copyOf(respawning);
    }
  }

  /**
   * A player.
   *
   * @param name what they are called; "You" for the one on this computer
   * @param x the middle of their feet, across, in world pixels
   * @param y the bottom of their feet, up, in world pixels
   * @param local whether they play on this computer
   */
  record PlayerObject(String name, double x, double y, boolean local) implements MapObject {
  }
}
