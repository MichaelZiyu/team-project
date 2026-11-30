package game.interactor.gameModel.scene;

import game.data.LoadTextureBoundary;
import game.interactor.World;
import game.interactor.gameModel.terrain.OverworldTerrain;
import game.interactor.gameModel.terrain.Terrain;
import game.interactor.gameModel.terrain.Trees;
import game.interactor.gameModel.terrain.render.RippleTiles;
import game.interactor.gameModel.terrain.render.TerrainChunks;
import game.interactor.gameModel.terrain.render.TerrainImages;
import game.interactor.gameModel.terrain.render.TerrainLight;
import game.interactor.gameModel.weather.Ground;
import game.interactor.outputData.RenderableData;
import game.interactor.outputData.RenderableData.RenderableItem;
import game.settings.GameSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Responsible for holding and managing anything that appears on the map: for now, the overworld's
 * terrain, generated from the world's seed.
 *
 * <p>The terrain is painted a chunk at a time around the camera ({@link TerrainChunks}), in the
 * light of the time of day and the weather, which comes from {@link Filter#terrainLight}. Its
 * layer is the terrain's chunks, fixed to the world, under everything else.
 */
public class GameMap extends Scene {

  private final Terrain terrain;
  private final Supplier<TerrainLight> light;
  private final TerrainChunks chunks;
  private final RippleTiles ripples;

  /** Ticks since the map was made, for timing the water's ripples. */
  private long ticks;

  /**
   * Creates the map of a world.
   *
   * @param seed the world seed; the same seed always makes the same terrain
   * @param textures loads the terrain's images
   * @param light how the terrain is lit now, asked each frame
   * @param viewWidthPx the screen width, in pixels
   * @param viewHeightPx the screen height, in pixels
   */
  public GameMap(
      long seed,
      LoadTextureBoundary textures,
      Supplier<TerrainLight> light,
      int viewWidthPx,
      int viewHeightPx) {
    this.terrain = OverworldTerrain.fromSeed(seed);
    this.light = light;
    this.chunks =
        TerrainChunks.create(
            terrain, new Trees(terrain, seed), new TerrainImages(textures), viewWidthPx,
            viewHeightPx);
    this.ripples = new RippleTiles(viewWidthPx, viewHeightPx);
  }

  /**
   * Returns the terrain.
   *
   * @return the overworld's terrain
   */
  public Terrain terrain() {
    return terrain;
  }

  /**
   * Returns the ground's heights, for weather to land on.
   *
   * @return the height of each tile, in levels
   */
  public Ground ground() {
    return terrain::heightAt;
  }

  /**
   * Moves the water's ripples on. The terrain itself does not change over time; it is painted as
   * it comes into view.
   */
  @Override
  public void tick(World world) {
    ticks++;
  }

  /**
   * Brings the terrain's chunks up to date around the camera, and returns them as one layer fixed
   * to the world.
   *
   * @param cameraX the camera's x position, in world pixels
   * @param cameraY the camera's y position, in world pixels
   * @param characters not used: nothing on the map stands in front of the characters
   * @return the terrain's layer, from the water at the back to the nearest terrain at the front
   */
  @Override
  public List<RenderableData.Layer> getRenderableLayers(
      double cameraX, double cameraY, List<RenderableData.RenderableItem> characters) {
    chunks.update(cameraX, cameraY, light.get());
    List<RenderableItem> painted = chunks.items();
    int water = chunks.waterCount();
    if (water == 0) {
      return List.of(RenderableData.Layer.inWorld(painted));
    }
    // The ripples go over the water and under the terrain, which hides them off the water.
    List<RenderableItem> items = new ArrayList<>(painted.subList(0, water));
    items.addAll(ripples.around(cameraX, cameraY, ticks / (double) GameSettings.FPS));
    items.addAll(painted.subList(water, painted.size()));
    return List.of(RenderableData.Layer.inWorld(items));
  }
}
