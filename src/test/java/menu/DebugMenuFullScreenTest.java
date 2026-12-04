package menu;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.stream.Stream;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLayeredPane;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class DebugMenuFullScreenTest {

  private static Stream<Component> all(Container in) {
    return Stream.of(in.getComponents()).flatMap(c ->
        Stream.concat(Stream.of(c), c instanceof Container k ? all(k) : Stream.empty()));
  }

  private static JSlider sliderIn(Container in) {
    return all(in).filter(JSlider.class::isInstance).map(JSlider.class::cast)
        .findFirst().orElse(null);
  }

  private static JDialog dialogOf(JFrame owner) {
    for (Window owned : owner.getOwnedWindows()) {
      if (owned instanceof JDialog dialog) {
        return dialog;
      }
    }
    throw new AssertionError("no debug window");
  }

  @Test
  void inFullScreenTheMenuIsDrawnInsideTheGameWindow() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      JFrame owner = new JFrame();
      owner.setSize(1200, 900);
      try {
        WeatherLightingDebug.Handle menu =
            WeatherLightingDebug.create(owner, () -> null, frame -> true);
        menu.setVisible(true);
        JLayeredPane layers = owner.getLayeredPane();
        JSlider slider = sliderIn(layers);
        assertNotNull(slider, "the menu is in the game window");
        assertFalse(slider.isFocusable(), "clicking it leaves the keys with the game");
        assertFalse(dialogOf(owner).isVisible(), "not as a window of its own");

        menu.setVisible(false);
        assertNull(sliderIn(layers), "hidden again");
      } finally {
        owner.dispose();
      }
    });
  }

  @Test
  void inAWindowTheMenuIsAWindowOfItsOwn() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      JFrame owner = new JFrame();
      owner.setSize(1200, 900);
      try {
        WeatherLightingDebug.Handle menu =
            WeatherLightingDebug.create(owner, () -> null, frame -> false);
        menu.setVisible(true);
        assertTrue(dialogOf(owner).isVisible());
        assertNull(sliderIn(owner.getLayeredPane()));
        menu.setVisible(false);
      } finally {
        owner.dispose();
      }
    });
  }
}
