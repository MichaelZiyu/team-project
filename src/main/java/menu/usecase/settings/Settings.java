package menu.usecase.settings;

import java.util.Objects;

/** An immutable snapshot of the configurable game settings. */
public final class Settings {
  private final FrameSize frameSize;
  private final boolean fullscreen;

  /** Creates windowed settings with the given window size. */
  public Settings(FrameSize frameSize) {
    this(frameSize, false);
  }

  /**
   * Creates settings.
   *
   * @param frameSize the window's size when it is not full screen
   * @param fullscreen whether the window fills the screen
   */
  public Settings(FrameSize frameSize, boolean fullscreen) {
    this.frameSize = Objects.requireNonNull(frameSize);
    this.fullscreen = fullscreen;
  }

  /**
   * Returns the window's size when it is not full screen.
   *
   * @return the size
   */
  public FrameSize frameSize() {
    return frameSize;
  }

  /**
   * Returns whether the window fills the screen.
   *
   * @return true for full screen
   */
  public boolean fullscreen() {
    return fullscreen;
  }

  /**
   * Returns these settings with another window size.
   *
   * @param frameSize the size
   * @return the settings, otherwise the same
   */
  public Settings withFrameSize(FrameSize frameSize) {
    return new Settings(frameSize, fullscreen);
  }

  /**
   * Returns these settings, full screen or not.
   *
   * @param fullscreen whether the window fills the screen
   * @return the settings, otherwise the same
   */
  public Settings withFullscreen(boolean fullscreen) {
    return new Settings(frameSize, fullscreen);
  }

  /**
   * A window's size.
   *
   * @param width its width, in pixels
   * @param height its height, in pixels
   */
  public record FrameSize(int width, int height) {
    @Override
    public String toString() {
      return width + " × " + height;
    }
  }
}
