package game.interactor.gamemodel.scene;

import game.data.LoadTextureBoundary;
import game.interactor.World;
import game.interactor.gamemodel.terrain.SavePointSites;
import game.interactor.gamemodel.terrain.OverworldTerrain;
import game.interactor.gamemodel.terrain.Terrain;
import game.interactor.gamemodel.terrain.TerrainGround;
import game.interactor.gamemodel.terrain.Trees;
import game.interactor.gamemodel.terrain.render.LightningTerrain;
import game.interactor.gamemodel.terrain.render.RippleTiles;
import game.interactor.gamemodel.terrain.render.TerraceCover;
import game.interactor.gamemodel.terrain.render.TerrainChunks;
import game.interactor.gamemodel.terrain.render.TerrainImages;
import game.interactor.gamemodel.terrain.render.TerrainLight;
import game.interactor.gamemodel.terrain.render.TreePainter;
import game.interactor.gamemodel.terrain.render.TreeSprites;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.RenderableItem;
import game.settings.GameSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Responsible for holding and managing anything that appears on the map: for now, the overworld's
 * terrain, generated from the world's seed, its trees, and where its save points stand.
 *
 * <p>The terrain is painted a chunk at a time around the camera ({@link TerrainChunks}), in the
 * light of the time of day and the weather, which comes from {@link Filter#terrainLight}. Its
 * layer is the terrain's chunks, fixed to the world, under everything else.
 */
public class GameMap extends Scene implements StandingProps {
  private static final long serialVersionUID = 1L;

  private transient Terrain terrain;
  private transient Trees treesModel;
  private transient SavePointSites savePointSites;
  private transient Supplier<TerrainLight> light;
  private transient TerrainChunks chunks;
  private transient RippleTiles ripples;
  private transient TreeSprites trees;
  private transient LightningSource lightning;
  private transient LightningTerrain strikes;

  /** How long before a strike to prepare its terrain lighting, in seconds. */
  static final double PREPARE_SECONDS = 2;

  /** Saved elapsed ticks, used to continue the water's ripple timing. */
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
    this(seed, textures, light, null, viewWidthPx, viewHeightPx);
  }

  /**
   * Creates the map of a world, its terrain lit by lightning too.
   *
   * @param seed the world seed; the same seed always makes the same terrain
   * @param textures loads the terrain's images
   * @param light how the terrain is lit now, asked each frame
   * @param lightning the lightning whose strikes light the terrain; null for none
   * @param viewWidthPx the screen width, in pixels
   * @param viewHeightPx the screen height, in pixels
   */
  public GameMap(
      long seed,
      LoadTextureBoundary textures,
      Supplier<TerrainLight> light,
      LightningSource lightning,
      int viewWidthPx,
      int viewHeightPx) {
    initialize(seed, textures, light, lightning, viewWidthPx, viewHeightPx);
  }

  /**
   * Rebuilds terrain and rendering resources after construction or loading.
   * Preserves the saved tick count.
   */
  public void initialize(
      long seed,
      LoadTextureBoundary textures,
      Supplier<TerrainLight> light,
      LightningSource lightning,
      int viewWidthPx,
      int viewHeightPx) {

    this.terrain = OverworldTerrain.fromSeed(seed);
    this.light = light;
    this.lightning = lightning;

    Trees terrainTrees = new Trees(terrain, seed);
    this.treesModel = terrainTrees;
    this.savePointSites = new SavePointSites(terrain, terrainTrees, seed);
    TerrainImages images = new TerrainImages(textures);

    this.chunks = TerrainChunks.create(
      terrain, terrainTrees, images, viewWidthPx, viewHeightPx);

    this.ripples = new RippleTiles(viewWidthPx, viewHeightPx);

    this.trees = new TreeSprites(
        terrainTrees,
        new TreePainter(images),
        viewWidthPx,
        viewHeightPx
  );

    if (lightning == null) {
      this.strikes = null;
    } else {
      this.strikes = new LightningTerrain(
          terrain, terrainTrees, images, viewWidthPx, viewHeightPx);
      lightning.showStrikesOnTerrain();
    }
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
   * Returns the terrain's trees.
   *
   * @return the trees
   */
  public Trees trees() {
    return treesModel;
  }

  /**
   * Returns where the save points stand on the terrain.
   *
   * @return the save points' places
   */
  public SavePointSites savePointSites() {
    return savePointSites;
  }

  /**
   * Returns the ground, for weather to land on and bodies to stand on.
   *
   * @return the height of each tile, in levels, and which are water
   */
  public Ground ground() {
    return new TerrainGround(terrain);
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
    double seconds = ticks / (double) GameSettings.FPS;
    List<RenderableItem> painted = chunks.items();
    int water = chunks.waterCount();
    // The ripples go over the water and under the terrain, which hides them off the water.
    List<RenderableItem> items = new ArrayList<>(painted.subList(0, water));
    if (water > 0) {
      items.addAll(ripples.around(cameraX, cameraY, seconds));
    }
    items.addAll(painted.subList(water, painted.size()));
    items.addAll(lightningStrike(cameraX, cameraY, seconds));
    return List.of(RenderableData.Layer.inWorld(items));
  }

  /**
   * Returns the trees around the camera, to stand among the characters. A tree fades while it
   * covers a character behind it, and its colour fades with the terrain's under a cloudy sky.
   */
  @Override
  public List<Prop> propsAround(
      double cameraX, double cameraY, List<RenderableItem> characters) {
    List<Prop> props = new ArrayList<>();
    for (TreeSprites.Sprite tree :
        trees.around(
            cameraX,
            cameraY,
            characters,
            light.get().saturation(),
            1.0 / GameSettings.FPS)) {
      props.add(new Prop(tree.item(), tree.depthY()));
    }
    return props;
  }

  /**
   * Returns the raised ground in front of each character that hides them, cut out of the painted
   * terrain, to draw over them.
   */
  @Override
  public List<Prop> coverings(List<Standing> characters) {
    List<RenderableItem> painted = chunks.items();
    List<RenderableItem> terrainImages = painted.subList(chunks.waterCount(), painted.size());
    Ground heights = ground();
    List<Prop> props = new ArrayList<>();
    for (Standing character : characters) {
      for (RenderableItem piece :
          TerraceCover.over(character.item(), character.elevation(), heights, terrainImages)) {
        props.add(new Prop(piece, character.item().y()));
      }
    }
    return props;
  }

  /**
   * Paints the terrain lit by the next strike ahead of it, holds the strike until that is ready,
   * and returns it while the strike is at its brightest, to lay over the usual terrain.
   */
  private List<RenderableItem> lightningStrike(double cameraX, double cameraY, double seconds) {
    if (lightning == null) {
      return List.of();
    }
    TerrainLight strike = lightning.upcomingStrike();
    if (lightning.secondsUntilStrike() < PREPARE_SECONDS) {
      strikes.prepare(strike, cameraX, cameraY);
    }
    lightning.setStrikeReady(strikes.isReadyFor(strike, cameraX, cameraY));
    strikes.setShowing(lightning.isStrikeBright());
    return strikes.items(seconds);
  }

  @Override
  public void loadTexture() {

  }
}
