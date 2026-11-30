package game.interactor.gameModel.terrain.render;

import game.interactor.gameModel.terrain.BlockPos;
import game.interactor.gameModel.terrain.BlockType;
import game.interactor.gameModel.terrain.CaveEntrance;
import game.interactor.gameModel.terrain.Terrain;
import game.interactor.gameModel.terrain.TerrainCoordinates;
import java.awt.geom.Area;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Creates the drawable pieces of the terrain; lets tests avoid loading images. */
public interface TileFactory {

  /**
   * Creates a tile's top surface.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param type the block type at that position
   * @param height the tile's terrace height
   * @return a renderable for the tile's top
   */
  TerrainPiece top(int blockX, int blockY, BlockType type, int height);

  /**
   * Creates one step of a tile's front face.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param tileType the block type on top of the tile
   * @param level the height level where this step starts
   * @param topStep whether this is the highest step, directly under the tile
   * @return a renderable for that step of the face
   */
  TerrainPiece face(int blockX, int blockY, BlockType tileType, int level, boolean topStep);

  /**
   * Creates a soft shadow lying on a tile's top.
   *
   * @param blockX the shaded tile's x coordinate, in blocks
   * @param blockY the shaded tile's y coordinate, in blocks
   * @param height the shaded tile's terrace height
   * @param layers the shadow cast from several sun positions, in the tile's own coordinates (y
   *     up), as from {@link SunShadows#softShadowOn}; at least one is not empty
   * @param strength how strong sunlight is, from 0 to 1, which scales the shadow's darkness
   * @return a renderable for the shadow
   */
  TerrainPiece shadow(int blockX, int blockY, int height, List<Area> layers, double strength);

  /**
   * Creates the warm overlay that lights a tile's top during the day.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param height the tile's terrace height
   * @param strength how strong sunlight is, from 0 (exclusive) to 1
   * @return a renderable for the overlay
   */
  TerrainPiece sunlight(int blockX, int blockY, int height, double strength);

  /**
   * Creates a glow that brightens a tile's top, as a lightning strike does.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param height the tile's terrace height
   * @param amount how strong the glow is, from 0 (exclusive) to 1 (white)
   * @return a renderable for the glow
   */
  TerrainPiece topGlow(int blockX, int blockY, int height, double amount);

  /**
   * Creates a darkening over one step of a tile's face, as a lightning strike leaves.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param level which step it covers
   * @param amount how dark it is, from 0 (exclusive) to 1 (black)
   * @return a renderable for the darkening
   */
  TerrainPiece faceDarkening(int blockX, int blockY, int level, double amount);

  /**
   * Creates a flower lying on a grass tile's top.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param height the tile's terrace height
   * @param name which flower (see {@link Flowers})
   * @return a renderable for the flower
   */
  TerrainPiece flower(int blockX, int blockY, int height, String name);

  /**
   * Creates one tile's part of a cave entrance's opening, lying on the tile's top.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param height the tile's terrace height
   * @param entrance the entrance covering the tile
   * @param surface the tile's block type, the ground the entrance opens in
   * @return a renderable for the tile's part of the opening
   */
  TerrainPiece caveEntrance(
      int blockX, int blockY, int height, CaveEntrance entrance, BlockType surface);

  /**
   * Creates a rim along one edge of a tile's top.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param type the tile's block type, which picks the rim colour
   * @param height the tile's terrace height
   * @param side which edge the rim runs along
   * @param light how much sunlight the edge catches, from 0 (dark) to 1 (bright)
   * @return a renderable for the rim
   */
  TerrainPiece rim(int blockX, int blockY, BlockType type, int height, Edge side, double light);

  /**
   * Creates a rim along one edge of a tile's top, gilded by golden hour. Pieces that do not
   * show golden hour can leave this out: by default the rim is not gilded.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param type the tile's block type, which picks the rim colour
   * @param height the tile's terrace height
   * @param side which edge the rim runs along
   * @param light how much sunlight the edge catches, from 0 (dark) to 1 (bright)
   * @param glow how strongly golden hour gilds it, from 0 (not at all) to 1 (bright orange-yellow)
   * @return a renderable for the rim
   */
  default TerrainPiece rim(
      int blockX, int blockY, BlockType type, int height, Edge side, double light, double glow) {
    return rim(blockX, blockY, type, height, side, light);
  }

  /**
   * Creates an ambient-occlusion gradient along one edge of a tile's top.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param height the tile's terrace height
   * @param edge the edge where the tile meets higher ground: back, left or right
   * @return a renderable for the gradient
   */
  TerrainPiece occlusion(int blockX, int blockY, int height, Edge edge);

  /**
   * Creates an ambient-occlusion shadow in a back corner of a tile's top, where only the
   * diagonal neighbour is higher.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param height the tile's terrace height
   * @param corner the corner touching the higher tile
   * @return a renderable for the shadow
   */
  TerrainPiece cornerOcclusion(int blockX, int blockY, int height, Corner corner);

  /**
   * Creates the cool overlay that shades one face step, so sides look darker than tops.
   *
   * @param blockX the tile's x coordinate, in blocks
   * @param blockY the tile's y coordinate, in blocks
   * @param level which step it covers
   * @return a renderable for the overlay
   */
  TerrainPiece faceShade(int blockX, int blockY, int level);
}
