package menu;

import java.awt.Component;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Remembers which keys are held on the game screen, so they can be let go of when something else
 * takes the keyboard, such as the in-game menu. Otherwise the key's release would go to the
 * menu, and the game would think it is still held: the player would keep walking.
 */
final class HeldKeys implements KeyListener {

  private final Set<Integer> held = new LinkedHashSet<>();

  @Override
  public void keyPressed(KeyEvent event) {
    held.add(event.getKeyCode());
  }

  @Override
  public void keyReleased(KeyEvent event) {
    held.remove(event.getKeyCode());
  }

  @Override
  public void keyTyped(KeyEvent event) {}

  /**
   * Returns a release for every key still held, and forgets them.
   *
   * @param source the component the releases come from
   * @return the releases, to hand to the game as if the keys had been let go
   */
  List<KeyEvent> releases(Component source) {
    List<KeyEvent> releases = new ArrayList<>();
    long now = System.currentTimeMillis();
    for (int keyCode : held) {
      releases.add(
          new KeyEvent(source, KeyEvent.KEY_RELEASED, now, 0, keyCode, KeyEvent.CHAR_UNDEFINED));
    }
    held.clear();
    return releases;
  }
}
