package game.interactor.gamemodel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.entities.EntityType;
import game.settings.GameSettings;

/** A small slime, out of a big one: weaker, it hops shorter, and killing it is worth nothing. */
public class SmallSlime extends Slime {
  private static final long serialVersionUID = 1L;

  /**
   * Creates a small slime.
   *
   * @param id its id
   * @param textureLoader loads its images
   */
  public SmallSlime(String id, LoadTextureBoundary textureLoader) {
    super(GameSettings.SMALL_SLIME_HP, GameSettings.SMALL_SLIME_HOP_DISTANCE,
        id, textureLoader);
  }

  @Override
  public EntityType getType() {
    return EntityType.SMALL_SLIME;
  }

  @Override
  public int getKillExp() {
    return 0;
  }

  /** It is as small as slimes get. */
  @Override
  protected void splitIntoSmallSlimes() {
  }

  @Override
  public int getWidth() {
    return GameSettings.SMALL_SLIME_WIDTH;
  }

  @Override
  public int getHeight() {
    return GameSettings.SMALL_SLIME_HEIGHT;
  }

  @Override
  public void loadTexture() {
    stateManager.loadTexture("textures/mobs/smallslime", getWidth(), getHeight());
  }
}
