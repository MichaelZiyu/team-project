package menu.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import menu.interface_adapter.start_menu.StartMenuViewModel;
import org.junit.jupiter.api.Test;

class StartMenuFitTest {

  private static Stream<Component> all(Container in) {
    return Stream.of(in.getComponents())
        .flatMap(c -> Stream.concat(Stream.of(c), c instanceof Container k ? all(k) : Stream.empty()));
  }

  private static StartMenuPanel laidOut(int width, int height) {
    StartMenuPanel title = new StartMenuPanel(new StartMenuViewModel(), () -> {}, () -> {}, () -> {}, () -> {});
    title.setSize(width, height);
    title.doLayout();
    for (Component child : title.getComponents()) {
      if (child instanceof Container container) {
        container.doLayout();
      }
    }
    return title;
  }

  private static JLabel titleLabel(StartMenuPanel panel) {
    return all(panel).filter(c -> c instanceof JLabel l && l.getText().contains("HalfGame"))
        .map(JLabel.class::cast).findFirst().orElseThrow();
  }

  @Test
  void onASmallWindowTheTitleShrinksSoEveryButtonFitsAndNothingCollapses() {
    StartMenuPanel title = laidOut(640, 480);
    Component card = title.getComponent(0);

    assertTrue(titleLabel(title).getFont().getSize() < StartMenuPanel.TITLE_FONT_SIZE, "smaller title");
    Dimension preferred = card.getPreferredSize();
    assertEquals(preferred.width, card.getWidth(), "laid out at its preferred width, not collapsed");
    for (Component c : all(title).filter(JButton.class::isInstance).toList()) {
      Rectangle bounds = SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), title);
      assertTrue(bounds.y + bounds.height <= 480, ((JButton) c).getText() + " is on the screen");
    }
  }

  @Test
  void onABigWindowTheTitleKeepsItsFullSize() {
    StartMenuPanel title = laidOut(1600, 900);
    assertEquals(StartMenuPanel.TITLE_FONT_SIZE, titleLabel(title).getFont().getSize());
  }
}
