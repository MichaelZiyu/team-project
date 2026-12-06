package menu.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.stream.Stream;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import menu.interfaceadapter.startmenu.StartMenuViewModel;
import org.junit.jupiter.api.Test;

class StartMenuFitTest {

  private static Stream<Component> all(Container in) {
    return Stream.of(in.getComponents())
        .flatMap(c -> Stream.concat(Stream.of(c),
        c instanceof Container k ? all(k) : Stream.empty()));
  }

  private static StartMenuPanel laidOut(int width, int height) {
    StartMenuPanel title = new StartMenuPanel(new StartMenuViewModel(), () -> {}, () -> {},
        () -> {}, () -> {});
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
    return all(panel).filter(c -> c instanceof JLabel l && l.getIcon() != null)
        .map(JLabel.class::cast).findFirst().orElseThrow();
  }

  /** How many screen pixels each of the logo's pixels takes. */
  private static int scale(StartMenuPanel panel) {
    Icon logo = titleLabel(panel).getIcon();
    assertEquals(0, logo.getIconWidth() % StartMenuPanel.LOGO_WIDTH, "whole pixels");
    return logo.getIconWidth() / StartMenuPanel.LOGO_WIDTH;
  }

  @Test
  void onSmallWindowTheTitleShrinksSoEveryButtonFitsAndNothingCollapses() {
    StartMenuPanel title = laidOut(640, 480);
    Component card = title.getComponent(0);

    assertTrue(scale(title) < StartMenuPanel.TITLE_SCALE, "smaller title");
    Dimension preferred = card.getPreferredSize();
    assertEquals(preferred.width, card.getWidth(),
        "laid out at its preferred width, not collapsed");
    for (Component c : all(title).filter(JButton.class::isInstance).toList()) {
      Rectangle bounds = SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), title);
      assertTrue(bounds.y + bounds.height <= 480, ((JButton) c).getText() + " is on the screen");
    }
  }

  @Test
  void onBigWindowTheTitleKeepsItsFullSize() {
    StartMenuPanel title = laidOut(1600, 900);
    assertEquals(StartMenuPanel.TITLE_SCALE, scale(title));
  }

  @Test
  void theTitleIsTheLogoAtWholePixels() {
    StartMenuPanel title = laidOut(800, 600);
    JLabel logo = titleLabel(title);
    assertEquals(StartMenuPanel.TITLE_SCALE, scale(title), "full size in the usual window");
    assertEquals(StartMenuPanel.LOGO_HEIGHT * StartMenuPanel.TITLE_SCALE,
        logo.getIcon().getIconHeight());
    assertEquals("Paper Minecraft", logo.getAccessibleContext().getAccessibleName());
  }
}
