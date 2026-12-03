package game.interactor.gameModel.cave.render;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.cave.CaveMover;
import game.interactor.outputData.RenderableData.RenderableItem;
import game.settings.GameSettings;

/**
 * The player in a side-view cave: walking left or right as they move, facing the viewer while
 * standing still, and facing the wall while climbing it. Uses the player's own sprites.
 *
 * <p>Call {@link #update} each tick; the walking frames only move on while the player's limbs do,
 * and the standing frames (blinking) always do. Ported from the terrain preview.
 */
public final class CavePlayerSprite {

  /** Where the player's sprite folders are among the game's textures. */
  static final String FOLDER = "textures/player/";

  private final Texture left;
  private final Texture right;
  private final Texture forward;
  private Texture current;
  private RenderableItem item;

  /**
   * Creates the sprite, loading the player's images.
   *
   * @param textures loads the player's sprite folders
   */
  public CavePlayerSprite(LoadTextureBoundary textures) {
    int width = GameSettings.PLAYER_WIDTH;
    int height = GameSettings.PLAYER_HEIGHT;
    this.left = textures.loadTexture(FOLDER + "moveleft", width, height);
    this.right = textures.loadTexture(FOLDER + "moveright", width, height);
    this.forward = textures.loadTexture(FOLDER + "rest", width, height);
    this.current = forward;
  }

  /**
   * Brings the sprite up to date with the body it shows.
   *
   * @param mover the player's body in the cave
   */
  public void update(CaveMover mover) {
    Texture next =
        switch (mover.pose()) {
          case LEFT, CLIMBING_LEFT -> left;
          case RIGHT, CLIMBING_RIGHT -> right;
          default -> forward;
        };
    if (next != current) {
      next.reset();
    } else if (next == forward || mover.isMoving()) {
      next.tick();
    }
    current = next;
    show(current, mover);
  }

  /**
   * Shows another picture of the player instead, such as attacking, until the next update.
   *
   * @param texture the picture
   * @param mover the player's body in the cave
   */
  public void show(Texture texture, CaveMover mover) {
    // This frame only, so the picture does not change while it is being drawn.
    Texture frame = new Texture(texture.getImage(), texture.getWidth(), texture.getHeight());
    item =
        new RenderableItem(
            frame, (int) Math.round(mover.feetX()), (int) Math.round(mover.feetY()));
  }

  /**
   * Returns the sprite, as last brought up to date.
   *
   * @return the player's picture, placed by the middle of their feet; null before the first update
   */
  public RenderableItem item() {
    return item;
  }
}
