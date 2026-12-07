package game.interactor.gamemodel.fixtures;

import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.weather.Ground;

/**
 * Something fixed to a place in the world that is not a character, such as a save point, a door or a
 * puddle of goo. It stands on the ground where it is put and is drawn there, among the
 * characters, or flat under them if it {@link #liesFlat lies flat}.
 *
 * <p>What else it does, it says by what it is: {@link Interactable} if someone uses it,
 * {@link Surface} if it does something to whoever stands on it.
 */
public abstract class Fixture {

  private final double footX;
  private final double footY;

  /** How high the ground it stands on is above the lowest ground, in pixels. */
  private double elevation;

  /**
   * Creates a fixture.
   *
   * @param x the middle of its foot, in world pixels
   * @param y the bottom of its foot, in world pixels
   */
  protected Fixture(double x, double y) {
    this.footX = x;
    this.footY = y;
  }

  /** Returns the middle of its foot: x, then y, in world pixels. */
  public final double[] getLocation() {
    return new double[] {footX, footY};
  }

  /** Returns how high the ground it stands on is above the lowest ground, in pixels. */
  public final double getElevation() {
    return elevation;
  }

  /** Stands it on the ground, as high as the ground is where it {@link #restsAt rests}. */
  public final void standOn(Ground ground) {
    double[] resting = restsAt();
    elevation = ground.heightAt(Ground.tileAt(resting[0]), Ground.tileAt(resting[1]))
        * (double) Ground.STEP_PX;
  }

  /**
   * Returns where its weight rests on the ground: x, then y, in world pixels. Its foot, unless
   * it lies spread out around another place.
   */
  protected double[] restsAt() {
    return getLocation();
  }

  /** Loads its pictures. */
  public abstract void loadTexture(LoadTextureBoundary loader);

  /**
   * Returns how it looks now, its foot at the bottom middle of the picture; null before its
   * pictures are loaded.
   */
  public abstract Texture getTexture();

  /** Moves it on by one tick, such as its animation. */
  public void tick() {
  }

  /** Returns whether it has gone from the world, such as goo that dried up. */
  public boolean isGone() {
    return false;
  }

  /** Returns whether it lies flat on the ground, under whoever walks over it. */
  public boolean liesFlat() {
    return false;
  }

  /**
   * Returns the sound it makes on and on, such as a flame's crackle, named by its file under the
   * sound folder without the ending; null for none.
   */
  public String getSoundLoop() {
    return null;
  }
}
