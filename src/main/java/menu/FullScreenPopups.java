package menu;

import javax.swing.PopupFactory;

/**
 * Chooses how dropdown lists are shown. In full screen the game window stays above every other
 * window, and on macOS a dropdown's list is a little window of its own, so it would open behind
 * the game, unseen. In full screen, lists are drawn inside the game window instead.
 */
final class FullScreenPopups {

  /** The factory in use before full screen, put back after it; null while windowed. */
  private static PopupFactory windowed;

  private FullScreenPopups() {}

  /**
   * Draws dropdown lists inside the window while in full screen, and as before otherwise.
   *
   * @param fullScreen whether the game window now fills the screen
   */
  static void use(boolean fullScreen) {
    if (fullScreen && windowed == null) {
      windowed = PopupFactory.getSharedInstance();
      // Swing's own factory draws a list inside the window whenever it fits there.
      PopupFactory.setSharedInstance(new PopupFactory());
    } else if (!fullScreen && windowed != null) {
      PopupFactory.setSharedInstance(windowed);
      windowed = null;
    }
  }
}
