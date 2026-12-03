package menu;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.awt.Component;
import java.awt.Container;
import javax.swing.JButton;
import menu.interface_adapter.save_list.SaveListViewModel;
import menu.view.SaveMenuPanel;
import org.junit.jupiter.api.Test;

class SaveMenuMultiplayerGoneTest {

  private static boolean hasButton(Container in, String text) {
    for (Component child : in.getComponents()) {
      if (child instanceof JButton button && text.equals(button.getText())) {
        return true;
      }
      if (child instanceof Container container && hasButton(container, text)) {
        return true;
      }
    }
    return false;
  }

  @Test
  void theSaveScreenHasNoMultiplayerButton() {
    SaveMenuPanel saves = new SaveMenuPanel(new SaveListViewModel(), key -> {}, () -> {});
    assertFalse(hasButton(saves, "Multiplayer"));
  }
}
