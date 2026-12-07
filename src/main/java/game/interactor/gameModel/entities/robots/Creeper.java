package game.interactor.gamemodel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.entities.EntityStats;
import game.interactor.gamemodel.entities.EntityType;
import game.interactor.gamemodel.entitystates.StatusState;
import game.interactor.gamemodel.fixtures.FixtureType;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.outputdata.commands.PlaceCommand;
import game.settings.GameSettings;
import java.awt.geom.Rectangle2D;

/**
 * A little critter, Claude's mascot, that wanders about until it sees a player within {@link
 * GameSettings#CREEPER_SIGHT_RANGE}, then goes after them, a little faster than a player walks.
 * A player who comes within {@link GameSettings#CREEPER_BURST_REACH} of its middle bursts it: it
 * hurts no one, but splatters at once into goo ({@link
 * game.interactor.gamemodel.fixtures.Goo}) all over the ground around it, which slows whoever
 * wades through it and hurts them for the time they spend in it, until it dries up.
 */
public class Creeper extends Mob {
  private static final long serialVersionUID = 1L;

  private static final String TEXTURES = "textures/mobs/creeper";

  /** Its animation of bursting into goo. */
  static final String BURST = "burst";

  /** Whether a player came near, and it is bursting. */
  private boolean bursting;

  /**
   * Creates a creeper.
   *
   * @param id its id
   * @param textureLoader loads its images
   */
  public Creeper(String id, LoadTextureBoundary textureLoader) {
    super(new EntityStats(
        GameSettings.CREEPER_HP,
        0,
        1,
        GameSettings.PLAYER_WALKING_SPEED * (1 + GameSettings.CREEPER_PACE_OVER_PLAYER)
    ), id, textureLoader);
  }

  @Override
  public EntityType getType() {
    return EntityType.CREEPER;
  }

  /**
   * Goes after the player nearest it if it sees them, or else wanders about; bursts once they
   * are within reach, and is gone once that has been seen.
   */
  @Override
  public void act(InteractiveEntity player) {
    if (bursting) {
      if (!stateManager.isBusy()) {
        stats.setHp(0);
      }
    } else if (isWithinBurstReach(player)) {
      burst();
    } else if (isNear(player, GameSettings.CREEPER_SIGHT_RANGE)) {
      pursue(player);
    } else {
      wander();
    }
  }

  /** Returns whether a player is within reach of its middle. */
  private boolean isWithinBurstReach(InteractiveEntity player) {
    if (!player.isTargetable() || !isCollidable()) {
      return false;
    }
    Rectangle2D mine = getBox();
    Rectangle2D theirs = player.getBox();
    return Math.hypot(theirs.getCenterX() - mine.getCenterX(),
        theirs.getCenterY() - mine.getCenterY()) <= GameSettings.CREEPER_BURST_REACH;
  }

  /**
   * Splatters, as everyone near sees and hears, its goo covering the ground around its middle
   * at once: a player running past is caught in it.
   */
  private void burst() {
    bursting = true;
    stand();
    stateManager.perform(BURST);
    makeSound(Sound.GOO_SPLAT);
    Rectangle2D box = getBox();
    InteractiveSystem.announce(
        new PlaceCommand(FixtureType.GOO, box.getCenterX(), box.getCenterY()));
  }

  /** Nothing more happens to a creeper that is bursting. */
  @Override
  public void addStatus(StatusState status) {
    if (!bursting) {
      super.addStatus(status);
    }
  }

  @Override
  public int getWidth() {
    return GameSettings.CREEPER_WIDTH;
  }

  @Override
  public int getHeight() {
    return GameSettings.CREEPER_HEIGHT;
  }

  @Override
  public void loadTexture() {
    stateManager.loadTexture(TEXTURES, GameSettings.CREEPER_WIDTH, GameSettings.CREEPER_HEIGHT);
  }

  @Override
  protected int getBaseDefense() {
    return GameSettings.CREEPER_DEFENSE;
  }

  @Override
  protected int getBaseMagicResist() {
    return GameSettings.CREEPER_MAGIC_RESIST;
  }
}
