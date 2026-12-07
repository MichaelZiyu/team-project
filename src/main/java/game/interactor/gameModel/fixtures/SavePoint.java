package game.interactor.gamemodel.fixtures;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Skin;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.systemboundaries.FixtureUser;
import game.interactor.gamemodel.systems.systemboundaries.WorldSpot;
import game.interactor.gamemodel.terrain.BlockPos;
import game.interactor.gamemodel.terrain.TerrainCoordinates;
import game.interactor.outputdata.commands.SoundCommand;
import game.settings.GameSettings;

/**
 * A save point where the map put it: a greatsword thrust slantwise into a rock, covering {@link
 * GameSettings#SAVE_POINT_BLOCKS} blocks each way. Whoever lights it comes back to life beside it
 * whenever they die, until they light another or travel to another: a player may light many, but
 * respawns at one only, the last they lit or travelled to. Used again by one who lit it, it
 * offers them to travel to any lit save point.
 *
 * <p>It is lit exactly while some player in the world lit it. Unlit, the rock is overgrown with
 * moss and the sword is crusted over with stone. Lit, it is gilded, briefly, and stands as a
 * statue of pure gold, glittering, until no one in the world has lit it any longer.
 */
public final class SavePoint extends Fixture implements Interactable {

  private static final String TEXTURES = "textures/fixtures/savepoint";

  /** How long it is gilded for, as it is lit, before its pictures are loaded. */
  static final int UNSEEN_GILDING_TICKS = 48;

  /** How it looks. */
  private enum Look {
    /** Mossy and crusted over with stone: no one lit it. */
    DORMANT,
    /** Turning to gold, as it has just been lit. */
    GILDING,
    /** A golden statue, glittering: someone lit it. */
    GOLDEN
  }

  private Texture dormant;
  private Texture gilding;
  private Texture golden;

  /** How it looks; null until it is first told whether it is lit. */
  private Look look;

  /** How many more ticks it is being gilded for; 0 unless it is being gilded. */
  private int gildingTicks;

  /**
   * Creates a save point.
   *
   * @param x the middle of its foot, in world pixels
   * @param y the bottom of its foot, in world pixels
   */
  public SavePoint(double x, double y) {
    super(x, y);
  }

  @Override
  public void loadTexture(LoadTextureBoundary loader) {
    int size = GameSettings.SAVE_POINT_SIZE;
    dormant = loader.loadTexture(TEXTURES + "/dormant", size, size);
    gilding = loader.loadTexture(TEXTURES + "/gilding", size, size);
    golden = loader.loadTexture(TEXTURES + "/golden", size, size);
  }

  @Override
  public Texture getTexture() {
    if (look == Look.GILDING) {
      return gilding;
    }
    return look == Look.GOLDEN ? golden : dormant;
  }

  /** Returns where whoever lit it comes back to life: x, then y, in world pixels. */
  public double[] getRespawnPoint() {
    WorldSpot spot = getRespawnSpot();
    return new double[] {spot.x(), spot.y()};
  }

  /** Returns where whoever lit it comes back to life. */
  public WorldSpot getRespawnSpot() {
    return respawnSpotAt(getLocation()[0], getLocation()[1]);
  }

  /**
   * Returns where a save point's foot is: the middle of the bottom edge of the blocks it covers.
   *
   * @param corner the tile under the bottom left corner of the blocks it covers
   */
  public static WorldSpot footOf(BlockPos corner) {
    return new WorldSpot(
        (corner.blockX() + GameSettings.SAVE_POINT_BLOCKS / 2.0) * TerrainCoordinates.BLOCK_SIZE_PX,
        corner.blockY() * (double) TerrainCoordinates.BLOCK_SIZE_PX);
  }

  /**
   * Returns where whoever lights a save point comes back to life.
   *
   * @param x the middle of its foot, in world pixels
   * @param y the bottom of its foot, in world pixels
   */
  public static WorldSpot respawnSpotAt(double x, double y) {
    return new WorldSpot(x, y - GameSettings.SAVE_POINT_RESPAWN_OFFSET);
  }

  /** Returns whether someone comes back to life at it. */
  public boolean isRespawnPointOf(FixtureUser user) {
    double[] theirs = user.getRespawnPoint();
    double[] mine = getRespawnPoint();
    return theirs[0] == mine[0] && theirs[1] == mine[1];
  }

  /** Returns whether someone lit it. */
  public boolean isLitBy(FixtureUser user) {
    return user.hasLit(getRespawnSpot());
  }

  /**
   * Lights it or puts it out, as whether anyone respawns at it says. Lit once it is known to be
   * dormant, it is gilded first; lit as it is first told, it is golden already.
   *
   * @param lit whether some player lit it
   */
  public void setLit(boolean lit) {
    if (!lit) {
      look = Look.DORMANT;
      gildingTicks = 0;
    } else if (look == Look.DORMANT) {
      look = Look.GILDING;
      if (gilding != null) {
        gilding.reset();
      }
      gildingTicks = gilding == null ? UNSEEN_GILDING_TICKS : gilding.getDurationTicks();
    } else if (look == null) {
      look = Look.GOLDEN;
    }
  }

  /** Returns whether someone lit it, as it was last told. */
  public boolean isLit() {
    return look == Look.GILDING || look == Look.GOLDEN;
  }

  /** Returns whether it is turning to gold, as it has just been lit. */
  public boolean isGilding() {
    return look == Look.GILDING;
  }

  /** Moves its look on: the glitter of gold, or the gilding, until it is golden. */
  @Override
  public void tick() {
    Texture shown = getTexture();
    if (shown != null) {
      shown.tick();
    }
    if (look == Look.GILDING && --gildingTicks <= 0) {
      look = Look.GOLDEN;
    }
  }

  @Override
  public double getReach() {
    return GameSettings.SAVE_POINT_REACH;
  }

  /**
   * Lights it for the user, as everyone near hears, making it where they come back to life; if
   * they lit it already, offers them to travel from it instead.
   */
  @Override
  public void interactWith(FixtureUser user) {
    WorldSpot spot = getRespawnSpot();
    if (user.hasLit(spot)) {
      user.askToTravelFrom(spot);
      return;
    }
    user.lightSavePoint(spot);
    double[] foot = getLocation();
    InteractiveSystem.announce(
        new SoundCommand(Sound.SAVE_POINT_LIGHT, Skin.DEFAULT, foot[0], foot[1]));
  }
}
