package game.interactor.gamemodel.worldmap;

import game.interactor.gamemodel.fixtures.SavePoint;
import game.interactor.gamemodel.systems.systemboundaries.FixtureUser;
import game.interactor.gamemodel.systems.systemboundaries.WorldSpot;
import game.interactor.gamemodel.terrain.BlockPos;
import game.interactor.gamemodel.terrain.SavePointSites;
import game.interactor.gamemodel.terrain.TerrainCoordinates;
import game.settings.GameSettings;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Finds the save points a map shows, and which of them are lit. */
public final class SavePointMarks {

  private SavePointMarks() {
  }

  /**
   * Returns the save points within an area, each lit if some player lit it.
   *
   * @param sites where the save points stand
   * @param players every player in the world
   * @param minBlockX the area's left edge, in blocks
   * @param minBlockY the area's bottom edge, in blocks
   * @param maxBlockX the area's right edge, in blocks
   * @param maxBlockY the area's top edge, in blocks
   */
  public static List<SavePointMark> within(SavePointSites sites,
      Collection<? extends FixtureUser> players,
      int minBlockX, int minBlockY, int maxBlockX, int maxBlockY) {
    List<SavePointMark> marks = new ArrayList<>();
    for (BlockPos corner : sites.within(minBlockX, minBlockY, maxBlockX, maxBlockY)) {
      marks.add(of(SavePoint.footOf(corner), players));
    }
    return marks;
  }

  /**
   * Returns a save point's mark.
   *
   * @param foot where its foot is
   * @param players every player in the world, any of whom may have lit it
   */
  public static SavePointMark of(WorldSpot foot, Collection<? extends FixtureUser> players) {
    WorldSpot spot = SavePoint.respawnSpotAt(foot.x(), foot.y());
    return at(foot, players.stream().anyMatch(player -> player.hasLit(spot)));
  }

  /**
   * Returns a save point's mark, in the middle of the blocks it covers.
   *
   * @param foot where its foot is
   * @param lit whether someone lit it
   */
  public static SavePointMark at(WorldSpot foot, boolean lit) {
    return new SavePointMark(foot.x(), foot.y() + middleAbove(), lit);
  }

  /** Returns how far above a save point's foot the middle of the blocks it covers is. */
  private static double middleAbove() {
    return GameSettings.SAVE_POINT_BLOCKS * TerrainCoordinates.BLOCK_SIZE_PX / 2.0;
  }
}
