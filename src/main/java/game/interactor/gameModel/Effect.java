package game.interactor.gamemodel;

/** Something seen at a place for as long as its animation takes to play once. */
public final class Effect {

  private final Texture texture;
  private final double middleX;
  private final double middleY;
  private int remainingTicks;

  /**
   * Creates an effect.
   *
   * @param texture its animation, which no one else may be playing
   * @param x its middle, as drawn in the world, in pixels
   * @param y its middle, as drawn in the world, in pixels
   */
  public Effect(Texture texture, double x, double y) {
    this.texture = texture;
    this.middleX = x;
    this.middleY = y;
    this.remainingTicks = texture.getDurationTicks();
  }

  /** Plays the animation on by one tick. */
  public void tick() {
    texture.tick();
    remainingTicks--;
  }

  public boolean isOver() {
    return remainingTicks <= 0;
  }

  public Texture getTexture() {
    return texture;
  }

  public double getX() {
    return middleX;
  }

  public double getY() {
    return middleY;
  }
}
