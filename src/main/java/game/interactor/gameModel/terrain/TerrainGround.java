package game.interactor.gameModel.terrain;

import game.interactor.gameModel.weather.Ground;

/**
 * The terrain as ground to stand on: its heights, and its water.
 *
 * @param terrain the terrain
 */
public record TerrainGround(Terrain terrain) implements Ground {

  @Override
  public int heightAt(int blockX, int blockY) {
    return terrain.heightAt(blockX, blockY);
  }

  @Override
  public boolean isWater(int blockX, int blockY) {
    return terrain.blockAt(blockX, blockY) == BlockType.WATER;
  }
}
