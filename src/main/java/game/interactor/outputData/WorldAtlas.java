package game.interactor.outputdata;

import java.awt.Graphics2D;

/**
 * A map of the world to look about, drawn as the minimap is, only bigger: the land, generated from
 * the world's seed wherever the map is moved to, even where the game never was, within a range
 * of the player; its save points, lit or not; and its players, as they were when it was opened.
 * Land not generated yet is drawn once it is, a little later. Safe to use from any thread; once
 * closed, it keeps nothing it generated.
 */
public interface WorldAtlas {

  /** Returns where the local player is, the world point the map starts in the middle of. */
  double[] home();

  /**
   * Draws the map.
   *
   * @param graphics what to draw on, its top left corner the map's
   * @param frame what part of the world it shows
   * @param tick how many ticks it has been shown for, which glitter and glow go by
   */
  void paint(Graphics2D graphics, MapFrame frame, int tick);

  /**
   * Returns where a world point is on the map.
   *
   * @return pixels from its left edge, then from its top edge
   */
  double[] toMap(MapFrame frame, double worldX, double worldY);

  /**
   * Returns how many of the map's pixels a world pixel takes up: the map is drawn this much
   * smaller than the world.
   */
  double scale();

  /** Returns the map moved, if need be, so that its middle is within its range of the player. */
  MapFrame keepInRange(MapFrame frame);

  /**
   * Returns what is drawn at a point of the map, if anything is.
   *
   * @param mapX pixels from the map's left edge
   * @param mapY pixels from the map's top edge
   * @return the nearest thing drawn there, or null if there is nothing
   */
  MapObject objectAt(MapFrame frame, double mapX, double mapY);

  /**
   * Returns the nearest thing of the same kind as one, more or less straight a way from it, within
   * a thousand blocks of it and the map's range of the player.
   *
   * @param from the one chosen now
   * @param right 1 to look right, -1 left, 0 neither
   * @param up 1 to look up, -1 down, 0 neither
   * @return the one found, or null if there is none that way
   */
  MapObject next(MapObject from, int right, int up);

  /** Stops generating land, and forgets all it generated. */
  void close();
}
