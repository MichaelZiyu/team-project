package menu.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import menu.view.InGameMenu.Connection;
import org.junit.jupiter.api.Test;

class InGameMenuTest {

  private final List<Boolean> toggled = new ArrayList<>();
  private int closed;
  private final InGameMenu menu = new InGameMenu(toggled::add, () -> closed++);

  private static boolean green(Color colour) {
    return colour.getGreen() > colour.getRed();
  }

  private void press(int keyCode) {
    Object name =
        menu.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
            .get(KeyStroke.getKeyStroke(keyCode, 0));
    menu.getActionMap().get(name).actionPerformed(new ActionEvent(menu, 0, ""));
  }

  @Test
  void switchingTheToggleReportsIt() {
    menu.toggle();
    menu.toggle();
    assertEquals(List.of(true, false), toggled);
  }

  @Test
  void connectedShowsGreenDot() {
    menu.showConnection(Connection.CONNECTED);
    assertTrue(green(menu.dotColour()));
    assertTrue(menu.isToggleOn());
    assertEquals("", menu.statusText());
  }

  @Test
  void failingShowsRedAndSaysSoAndTurnsTheToggleOff() {
    menu.showConnection(Connection.FAILED);
    assertFalse(green(menu.dotColour()));
    assertEquals("Could not connect to the server.", menu.statusText());
    assertFalse(menu.isToggleOn());
  }

  @Test
  void connectingIsStillRed() {
    menu.showConnection(Connection.CONNECTING);
    assertFalse(green(menu.dotColour()));
    assertEquals("Connecting…", menu.statusText());
  }

  @Test
  void mkeyAndEscapeClose() {
    press(KeyEvent.VK_M);
    press(KeyEvent.VK_ESCAPE);
    assertEquals(2, closed);
  }

  @Test
  void saveAndQuitRunsItsCallback() {
    int[] quits = {0};
    InGameMenu withQuit = new InGameMenu(on -> {}, on -> {}, () -> {}, () -> quits[0]++);
    Components.button(withQuit, "Save and Quit").doClick();
    assertEquals(1, quits[0]);
  }

  @Test
  void visitorLeavesInsteadOfSaving() {
    InGameMenu withQuit = new InGameMenu(on -> {}, on -> {}, () -> {}, () -> {});
    withQuit.setVisiting(true);
    Components.button(withQuit, "Leave World");
    withQuit.setVisiting(false);
    Components.button(withQuit, "Save and Quit");
  }

  @Test
  void skinOpensTheSkinList() {
    int[] opened = {0};
    InGameMenu withSkin =
        new InGameMenu(toggled::add, debug -> {}, () -> closed++, () -> {}, () -> opened[0]++);
    Components.button(withSkin, "Skin").doClick();
    assertEquals(1, opened[0]);
  }
}
