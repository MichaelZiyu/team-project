package menu;

import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.event.MouseEvent;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.SwingUtilities;

/**
 * Plays a click whenever a button or toggle is clicked with the mouse, anywhere in the app: menu
 * buttons, checkboxes, toggle buttons and dropdowns. Keys, such as M opening the in-game menu,
 * make no sound.
 */
public final class ClickSound {

  /** The click, on the classpath. */
  static final String SOUND = "/sounds/ui/click.wav";

  private final Clip clip;

  private ClickSound(Clip clip) {
    this.clip = clip;
  }

  /**
   * Starts clicking: from now on, every click on a button or toggle plays the sound. Does nothing
   * if the sound cannot be played, as on a computer with no sound.
   */
  public static void install() {
    Clip clip = open();
    if (clip == null) {
      return;
    }
    ClickSound sound = new ClickSound(clip);
    Toolkit.getDefaultToolkit().addAWTEventListener(
        event -> {
          if (event instanceof MouseEvent mouse && isClick(mouse)) {
            sound.play();
          }
        },
        AWTEvent.MOUSE_EVENT_MASK);
  }

  /**
   * Returns whether a mouse event clicks a button or toggle. A button clicks when the left button
   * is let go over it after being pressed on it, as Swing decides; a dropdown clicks when it is
   * pressed, which opens it.
   *
   * @param event a mouse event, seen before the component handles it
   * @return whether it is a click to sound
   */
  static boolean isClick(MouseEvent event) {
    if (event.getButton() != MouseEvent.BUTTON1 || !event.getComponent().isEnabled()) {
      return false;
    }
    if (event.getComponent() instanceof JComboBox<?>) {
      return event.getID() == MouseEvent.MOUSE_PRESSED;
    }
    if (event.getComponent() instanceof AbstractButton button
        && event.getID() == MouseEvent.MOUSE_RELEASED) {
      // A dropdown's arrow is a button of its own: the dropdown already clicked when pressed.
      boolean dropdownArrow =
          SwingUtilities.getAncestorOfClass(JComboBox.class, button) != null;
      return !dropdownArrow && button.getModel().isArmed() && button.getModel().isPressed();
    }
    return false;
  }

  /** Plays the click from its start, cutting off one still playing. */
  private void play() {
    clip.stop();
    clip.setFramePosition(0);
    clip.start();
  }

  private static Clip open() {
    try (InputStream in = ClickSound.class.getResourceAsStream(SOUND)) {
      if (in == null) {
        return null;
      }
      AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(in));
      Clip clip = AudioSystem.getClip();
      clip.open(audio);
      return clip;
    } catch (IOException | UnsupportedAudioFileException | LineUnavailableException
        | IllegalArgumentException | SecurityException noSound) {
      return null;
    }
  }
}
