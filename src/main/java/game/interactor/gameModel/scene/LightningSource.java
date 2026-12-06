package game.interactor.gameModel.scene;

import game.interactor.gameModel.terrain.render.TerrainLight;

/**
 * What the map needs to light its terrain by lightning: the next strike, planned ahead so its
 * picture can be painted in time, and a say in when it goes ahead. {@link FilterScene} gives it, from
 * the weather.
 */
public interface LightningSource {

  /**
   * Says that the terrain shows strikes itself, so the weather can leave its white wash out of the
   * brightest moments, which the terrain's own strike lighting shows instead.
   */
  void showStrikesOnTerrain();

  /**
   * Returns how the next strike will light the terrain.
   *
   * @return the strike's light
   */
  TerrainLight upcomingStrike();

  /**
   * Returns how long until the next strike is due.
   *
   * @return seconds; 0 if due now, infinite if there is no thunderstorm
   */
  double secondsUntilStrike();

  /**
   * Says whether a due strike may go ahead: once its picture of the terrain is painted.
   *
   * @param ready {@code true} once the terrain lit by it is ready to show
   */
  void setStrikeReady(boolean ready);

  /**
   * Returns whether this is one of a flash's brightest moments, when the terrain lit by the strike
   * shows.
   *
   * @return {@code true} during the brightest part of a strong stroke
   */
  boolean isStrikeBright();
}
