package menu;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.event.MouseEvent;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JToggleButton;
import org.junit.jupiter.api.Test;

class ClickSoundTest {

  private static MouseEvent mouse(Component on, int id, int button) {
    return new MouseEvent(on, id, 0, 0, 5, 5, 1, false, button);
  }

  /** A button the mouse is pressed on and still over: releasing it now clicks it. */
  private static <T extends AbstractButton> T held(T button) {
    button.getModel().setArmed(true);
    button.getModel().setPressed(true);
    return button;
  }

  private static boolean clicks(Component on, int id) {
    return ClickSound.isClick(mouse(on, id, MouseEvent.BUTTON1));
  }

  @Test
  void releasingAHeldButtonClicks() {
    assertTrue(clicks(held(new JButton("Start")), MouseEvent.MOUSE_RELEASED));
  }

  @Test
  void togglesClickToo() {
    assertTrue(clicks(held(new JCheckBox("Rain")), MouseEvent.MOUSE_RELEASED));
    assertTrue(clicks(held(new JToggleButton("On")), MouseEvent.MOUSE_RELEASED));
  }

  @Test
  void pressingADropdownClicks() {
    assertTrue(clicks(new JComboBox<>(new String[] {"a", "b"}), MouseEvent.MOUSE_PRESSED));
  }

  @Test
  void onlyOncePerClick() {
    JButton button = held(new JButton("Start"));
    assertFalse(clicks(button, MouseEvent.MOUSE_PRESSED));
    assertFalse(clicks(button, MouseEvent.MOUSE_CLICKED));
  }

  @Test
  void notWhenTheMouseLeftTheButtonFirst() {
    JButton button = held(new JButton("Start"));
    button.getModel().setArmed(false);
    assertFalse(clicks(button, MouseEvent.MOUSE_RELEASED));
  }

  @Test
  void notOnADisabledButtonOrDropdown() {
    JButton button = held(new JButton("Delete World"));
    button.setEnabled(false);
    assertFalse(clicks(button, MouseEvent.MOUSE_RELEASED));
    JComboBox<String> dropdown = new JComboBox<>(new String[] {"a"});
    dropdown.setEnabled(false);
    assertFalse(clicks(dropdown, MouseEvent.MOUSE_PRESSED));
  }

  @Test
  void notWithOtherMouseButtonsOrOnOtherThings() {
    assertFalse(ClickSound.isClick(
        mouse(held(new JButton("Start")), MouseEvent.MOUSE_RELEASED, MouseEvent.BUTTON3)));
    assertFalse(clicks(new JLabel("Title"), MouseEvent.MOUSE_RELEASED));
  }

  @Test
  void theSoundIsThere() {
    assertNotNull(ClickSound.class.getResource(ClickSound.SOUND));
  }
}
