package menu.view;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.swing.AbstractButton;
import javax.swing.JButton;

/** Finds the parts of a screen, for tests. */
final class Components {

  private Components() {}

  static List<Component> all(Container in) {
    List<Component> found = new ArrayList<>();
    for (Component child : in.getComponents()) {
      found.add(child);
      if (child instanceof Container container) {
        found.addAll(all(container));
      }
    }
    return found;
  }

  static <T extends Component> T find(Container in, Class<T> type, Predicate<T> which) {
    return all(in).stream().filter(type::isInstance).map(type::cast).filter(which)
        .findFirst().orElseThrow(() -> new AssertionError("Not found: " + type.getSimpleName()));
  }

  static JButton button(Container in, String text) {
    return find(in, JButton.class, button -> text.equals(button.getText()));
  }

  /** Whether a part is shown: it and everything it sits in, up to {@code in}. */
  static boolean shown(Component part, Container in) {
    for (Component at = part; at != null && at != in; at = at.getParent()) {
      if (!at.isVisible()) {
        return false;
      }
    }
    return true;
  }

  static List<String> shownButtonTexts(Container in) {
    return all(in).stream().filter(JButton.class::isInstance).map(JButton.class::cast)
        .filter(button -> shown(button, in))
        .map(AbstractButton::getText).filter(text -> !text.isEmpty()).toList();
  }

  static List<String> buttonTexts(Container in) {
    return all(in).stream().filter(JButton.class::isInstance).map(JButton.class::cast)
        .map(AbstractButton::getText).filter(text -> !text.isEmpty()).toList();
  }
}
