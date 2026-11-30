package game.interactor.gameModel.terrain.render;

import java.awt.geom.Area;
import java.util.List;
import game.interactor.gameModel.terrain.BlockType;
import game.interactor.gameModel.terrain.CaveEntrance;

/** Creates the standard terrain pieces, showing the images in {@code textures/topdown/terrain}. */
final class PlaceholderPieces implements TileFactory {

  @Override
  public TerrainPiece top(int blockX, int blockY, BlockType type, int height) {
    return new TileRenderable(blockX, blockY, type, height);
  }

  @Override
  public TerrainPiece face(int blockX, int blockY, BlockType tileType, int level, boolean topStep) {
    return new FaceRenderable(blockX, blockY, tileType, level, topStep);
  }

  @Override
  public TerrainPiece shadow(
      int blockX, int blockY, int height, List<Area> layers, double strength) {
    return new ShadowRenderable(blockX, blockY, height, layers, strength);
  }

  @Override
  public TerrainPiece sunlight(int blockX, int blockY, int height, double strength) {
    return new SunlightRenderable(blockX, blockY, height, strength);
  }

  @Override
  public TerrainPiece caveEntrance(
      int blockX, int blockY, int height, CaveEntrance entrance, BlockType surface) {
    return new CaveEntranceRenderable(blockX, blockY, height, entrance, surface);
  }

  @Override
  public TerrainPiece flower(int blockX, int blockY, int height, String name) {
    return new FlowerRenderable(blockX, blockY, height, name);
  }

  @Override
  public TerrainPiece topGlow(int blockX, int blockY, int height, double amount) {
    return TintRenderable.topGlow(blockX, blockY, height, amount);
  }

  @Override
  public TerrainPiece faceDarkening(int blockX, int blockY, int level, double amount) {
    return TintRenderable.faceDarkening(blockX, blockY, level, amount);
  }

  @Override
  public TerrainPiece rim(
      int blockX, int blockY, BlockType type, int height, Edge side, double light) {
    return new RimRenderable(blockX, blockY, type, height, side, light);
  }

  @Override
  public TerrainPiece rim(
      int blockX, int blockY, BlockType type, int height, Edge side, double light, double glow) {
    return new RimRenderable(blockX, blockY, type, height, side, light, glow);
  }

  @Override
  public TerrainPiece occlusion(int blockX, int blockY, int height, Edge edge) {
    return new OcclusionRenderable(blockX, blockY, height, edge);
  }

  @Override
  public TerrainPiece cornerOcclusion(int blockX, int blockY, int height, Corner corner) {
    return new CornerOcclusionRenderable(blockX, blockY, height, corner);
  }

  @Override
  public TerrainPiece faceShade(int blockX, int blockY, int level) {
    return new FaceShadeRenderable(blockX, blockY, level);
  }
}
