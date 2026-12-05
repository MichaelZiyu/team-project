package menu.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import org.junit.jupiter.api.Test;

class SkinMenuTest {

  private final List<String> applied = new ArrayList<>();
  private int cancelled;
  private final SkinMenu menu =
      new SkinMenu(
          List.of(option("default"), option("gpt"), option("claude")),
          applied::add,
          () -> cancelled++);

  private static SkinMenu.Option option(String id) {
    return new SkinMenu.Option(id, new BufferedImage(45, 64, BufferedImage.TYPE_INT_ARGB), 90, 128);
  }

  private void press(int keyCode) {
    Object name =
        menu.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
            .get(KeyStroke.getKeyStroke(keyCode, 0));
    menu.getActionMap().get(name).actionPerformed(new ActionEvent(menu, 0, ""));
  }

  private List<JToggleButton> skins() {
    return Components.all(menu).stream()
        .filter(JToggleButton.class::isInstance).map(JToggleButton.class::cast).toList();
  }

  @Test
  void everySkinIsListedWithCancelAndApply() {
    assertEquals(3, skins().size());
    assertEquals(List.of("Cancel", "Apply"), Components.buttonTexts(menu));
  }

  @Test
  void theWornSkinIsChosenAtFirst() {
    menu.showWorn("gpt");
    assertTrue(skins().get(1).isSelected());
    Components.button(menu, "Apply").doClick();
    assertEquals(List.of("gpt"), applied);
  }

  @Test
  void applyGivesTheChosenSkin() {
    menu.showWorn("default");
    skins().get(2).doClick();
    Components.button(menu, "Apply").doClick();
    assertEquals(List.of("claude"), applied);
  }

  @Test
  void cancelChangesNothing() {
    menu.showWorn("default");
    skins().get(1).doClick();
    Components.button(menu, "Cancel").doClick();
    assertEquals(1, cancelled);
    assertEquals(List.of(), applied);
  }

  @Test
  void theArrowsChooseAndEnterApplies() {
    menu.showWorn("claude");
    press(KeyEvent.VK_RIGHT);
    press(KeyEvent.VK_ENTER);
    press(KeyEvent.VK_LEFT);
    press(KeyEvent.VK_ENTER);
    assertEquals(List.of("default", "claude"), applied);
    press(KeyEvent.VK_ESCAPE);
    assertEquals(1, cancelled);
  }
}
