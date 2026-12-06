package game.interactor.gameModel.scene.cave;

import game.interactor.gameModel.weather.Ground;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.data.LoadTextureBoundary;
import game.interactor.World;
import game.interactor.gameModel.scene.Scene;
import game.interactor.gameModel.scene.cave.render.CaveDarkness;
import game.interactor.gameModel.scene.cave.render.CavePlayerSprite;
import game.interactor.gameModel.scene.cave.render.SideCaveScene;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.interactor.gameModel.terrain.CaveEntrance;
import game.interactor.gameModel.terrain.Terrain;
import game.interactor.gameModel.terrain.TerrainCoordinates;
import game.interactor.outputData.RenderableData;
import game.interactor.outputData.RenderableData.RenderableItem;
import game.interactor.gameModel.core.GameSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The caves under the overworld, seen from the side.
 *
 * <p>Stepping onto a cave entrance takes the player down into its cave ({@link SideCave}): a
 * side-view world of rock with gravity, where A and D walk, W jumps, holding W and the direction of
 * a wall climbs it, and the direction away lets go ({@link CaveMover}). The cave is drawn in
 * one-point perspective ({@link SideCaveScene}), in the darkness of the player's lantern
 * ({@link CaveDarkness}). Walking left at the far end of the ledge they arrived on takes them back
 * up, just south of the entrance.
 *
 * <p>While the player is in a cave, this scene moves them, instead of their usual walking, and
 * draws the cave over the whole view, so it must come before the scenes it covers. Out of caves,
 * it draws nothing. Ported from the terrain preview's testing window.
 */
public class Caves extends Scene {

  private static final long serialVersionUID = 1L;

  /** How far south of an entrance's opening the player comes back up, in pixels. */
  static final int RETURN_SOUTH_PX = 48;

  private final transient Terrain terrain;
  private final transient LoadTextureBoundary textures;
  private final transient Supplier<? extends Entity> player;
  private final int viewWidthPx;
  private final int viewHeightPx;

  /** The cave the player is in, and everything to do with it; null in the overworld. */
  private transient Visit visit;

  /** The ground the player stood on before going down, given back as they come up. */
  private transient Ground groundAbove;
  private transient volatile boolean toggleRequested;
  private transient volatile double toggleMaxDistancePx;

  /** Being in a cave: the cave, the player's body in it, its pictures, and the way back. */
  private record Visit(
      SideCave cave,
      CaveMover mover,
      SideCaveScene scene,
      CavePlayerSprite sprite,
      CaveDarkness darkness,
      double returnX,
      double returnY) {}

  /**
   * Creates the caves under a terrain.
   *
   * @param terrain the overworld, whose entrances lead into the caves
   * @param textures loads the caves' and the player's images
   * @param player the player who goes into them
   * @param viewWidthPx the view's width, in pixels
   * @param viewHeightPx the view's height, in pixels
   */
  public Caves(
      Terrain terrain,
      LoadTextureBoundary textures,
      Supplier<? extends Entity> player,
      int viewWidthPx,
      int viewHeightPx) {
    this.terrain = terrain;
    this.textures = textures;
    this.player = player;
    this.viewWidthPx = viewWidthPx;
    this.viewHeightPx = viewHeightPx;
  }

  /**
   * Returns whether the player is in a cave.
   *
   * @return {@code true} underground
   */
  public boolean isInCave() {
    return visit != null;
  }

  /** Ends the player's visit to a cave, if any, leaving it to the caller where they go. */
  public void leave() {
    if (visit != null) {
      // Back among the others, who can reach them again.
      player.get().setGround(groundAbove);
      InteractiveSystem.register(player.get());
      visit = null;
    }
  }

  /**
   * Requests toggling between the overworld and the nearest cave within {@code maxDistancePx}
   * on the next game tick.
   */
  public void requestToggleNearest(double maxDistancePx) {
    this.toggleMaxDistancePx = maxDistancePx;
    this.toggleRequested = true;
  }

  /**
   * Takes the player into a cave when they step onto its entrance; in a cave, moves them as they
   * press, and takes them back up at the way out.
   */
  @Override
  public void tick(World world) {
    Entity body = player.get();
    if (body == null) {
      return;
    }
    double[] at = body.getLocation();
    if (toggleRequested) {
      toggleRequested = false;
      if (visit != null) {
        body.setLocation(visit.returnX(), visit.returnY());
        leave();
        return;
      }
      List<CaveEntrance> near = terrain.caveEntrancesNear(at[0], at[1], toggleMaxDistancePx);
      if (!near.isEmpty()) {
        enter(near.get(0), body);
        return;
      }
    }
    if (visit == null) {
      CaveEntrance entrance =
          terrain.caveEntranceAt(
              TerrainCoordinates.pixelToBlock(at[0]), TerrainCoordinates.pixelToBlock(at[1]));
      if (entrance != null) {
        enter(entrance, body);
      }
      return;
    }
    CaveMover.Input input = input(body.getStateMachine());
    if (input.left() && visit.cave().isAtWayOut(visit.mover().feetX())) {
      body.setLocation(visit.returnX(), visit.returnY());
      leave();
      return;
    }
    visit.mover().update(1.0 / GameSettings.FPS, input);
    body.soundSteps(visit.mover().isGrounded() && visit.mover().isMoving());
    visit.sprite().setSkin(body.getSkin());
    visit.sprite().update(visit.mover());
    if (body.getStateMachine().isBusy()) {
      visit.sprite().show(body.getTexture(), visit.mover());
    }
    stand(body);
  }

  @Override
  public void loadTexture(){}

  /** Takes the player down into the cave below an entrance, onto its spawn ledge. */
  private void enter(CaveEntrance entrance, Entity body) {
    SideCave cave = SideCave.below(entrance);
    int block = TerrainCoordinates.BLOCK_SIZE_PX;
    CaveMover mover =
        new CaveMover(
            cave::isSolid,
            cave.spawnPoint().blockX() * block + block / 2.0,
            cave.spawnPoint().blockY() * block);
    CavePlayerSprite sprite = new CavePlayerSprite(textures, body.getSkin());
    sprite.update(mover);
    visit =
        new Visit(
            cave,
            mover,
            new SideCaveScene(cave, textures, viewWidthPx, viewHeightPx),
            sprite,
            new CaveDarkness(viewWidthPx, viewHeightPx),
            entrance.centreX(),
            entrance.minY() * (double) block - RETURN_SOUTH_PX);
    // The others are in the overworld, where the same coordinates are another place: nothing
    // there interacts with the player, and the overworld's ground is not under them.
    InteractiveSystem.unregister(body);
    groundAbove = body.getGround();
    body.setGround(null);
    body.knockBack(0, 0);
    stand(body);
  }

  /**
   * Puts the player where their body in the cave is, and stops their usual walking, so the camera
   * follows the body exactly.
   */
  private void stand(Entity body) {
    body.setLocation(visit.mover().feetX(), visit.mover().feetY());
    body.setVelocity(new double[] {0, 0});
  }

  /** Reads what the player is pressing from their movement: up the screen is W. */
  static CaveMover.Input input(EntityStateMachine state) {
    int across = state.getHorizontalDirection();
    int upDown = state.getVerticalDirection();
    return new CaveMover.Input(across < 0, across > 0, upDown < 0, upDown > 0, state.isRunning());
  }

  /**
   * Draws the cave over the whole view while the player is in one: the cave in perspective and
   * the player, fixed to the cave, then the darkness over the view. Nothing in the overworld.
   */
  @Override
  public List<RenderableData.Layer> getRenderableLayers(
      double cameraX, double cameraY, List<RenderableItem> characters) {
    if (visit == null) {
      return List.of();
    }
    visit.scene().update(cameraX, cameraY);
    List<RenderableItem> cave = new ArrayList<>(visit.scene().items());
    if (visit.sprite().item() != null) {
      cave.add(visit.sprite().item());
    }
    RenderableItem darkness = new RenderableItem(visit.darkness().texture(), 0, 0);
    return List.of(
        RenderableData.Layer.inWorld(cave), RenderableData.Layer.onScreen(List.of(darkness)));
  }
}
