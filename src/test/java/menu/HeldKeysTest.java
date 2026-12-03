package menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.util.List;
import javax.swing.JPanel;
import org.junit.jupiter.api.Test;

class HeldKeysTest {

  private final JPanel source = new JPanel();

  private KeyEvent key(int id, int code) {
    return new KeyEvent(source, id, 0, 0, code, KeyEvent.CHAR_UNDEFINED);
  }

  @Test
  void keysStillHeldAreReleasedAndOthersAreNot() {
    HeldKeys held = new HeldKeys();
    held.keyPressed(key(KeyEvent.KEY_PRESSED, KeyEvent.VK_W));
    held.keyPressed(key(KeyEvent.KEY_PRESSED, KeyEvent.VK_D));
    held.keyReleased(key(KeyEvent.KEY_RELEASED, KeyEvent.VK_D));

    List<KeyEvent> releases = held.releases(source);

    assertEquals(1, releases.size());
    assertEquals(KeyEvent.KEY_RELEASED, releases.getFirst().getID());
    assertEquals(KeyEvent.VK_W, releases.getFirst().getKeyCode());
    assertTrue(held.releases(source).isEmpty(), "once let go, they are forgotten");
  }
}
