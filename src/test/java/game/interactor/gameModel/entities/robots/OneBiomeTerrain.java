package game.interactor.gameModel.entities.robots;

import game.interactor.gameModel.terrain.Biome;
import game.interactor.gameModel.terrain.BlockPos;
import game.interactor.gameModel.terrain.BlockType;
import game.interactor.gameModel.terrain.Chunk;
import game.interactor.gameModel.terrain.Terrain;

/** Terrain of one biome everywhere, at one height: 0 for water. Only that can be asked of it. */
record OneBiomeTerrain(Biome biome, int height) implements Terrain {

  OneBiomeTerrain(Biome biome) {
    this(biome, 1);
  }

  @Override
  public BlockType blockAt(int blockX, int blockY) {
    throw new UnsupportedOperationException();
  }

  @Override
  public int heightAt(int blockX, int blockY) {
    return height;
  }

  @Override
  public Biome biomeAt(int blockX, int blockY) {
    return biome;
  }

  @Override
  public Chunk chunkAt(int chunkX, int chunkY) {
    throw new UnsupportedOperationException();
  }

  @Override
  public BlockPos spawnPoint() {
    throw new UnsupportedOperationException();
  }
}
