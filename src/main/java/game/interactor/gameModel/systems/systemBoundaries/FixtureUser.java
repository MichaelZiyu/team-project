package game.interactor.gamemodel.systems.systemboundaries;

import java.util.List;

/**
 * Everything a fixture may know about, and do to, whoever uses it, such as a save point someone
 * lights. Fixtures depend on this, not on any kind of entity.
 */
public interface FixtureUser extends Collidable {

  /**
   * Makes a place where the user comes back to life after dying, instead of where they did
   * before.
   *
   * @param x the middle of their feet there, in world pixels
   * @param y the bottom of their feet there, in world pixels
   */
  void setRespawnPoint(double x, double y);

  /** Returns where the user comes back to life after dying: x, then y, in world pixels. */
  double[] getRespawnPoint();

  /**
   * Lights a save point for the user: they may travel to it from any lit save point, and come
   * back to life at it from now on, until they light or travel to another.
   *
   * @param spot where they come back to life at it
   */
  void lightSavePoint(WorldSpot spot);

  /**
   * Returns whether the user lit a save point.
   *
   * @param spot where they would come back to life at it
   */
  boolean hasLit(WorldSpot spot);

  /** Returns the save points the user lit, by where they come back to life at each. */
  List<WorldSpot> getLitSavePoints();

  /**
   * Asks to travel from a save point the user lit to another lit one; the world offers them the
   * ways.
   *
   * @param from where they would come back to life at the save point they travel from
   */
  void askToTravelFrom(WorldSpot from);
}
