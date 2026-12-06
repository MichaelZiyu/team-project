package menu.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.serveraccess.MultiplayerSession.WorldInfo;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import menu.interfaceadapter.startmenu.StartMenuViewModel;
import org.junit.jupiter.api.Test;

class MultiplayerMenuTest {

  private static Stream<Component> all(Container in) {
    return Stream.of(in.getComponents())
        .flatMap(c -> Stream.concat(Stream.of(c),
        c instanceof Container k ? all(k) : Stream.empty()));
  }

  private static List<String> buttons(Container in) {
    return all(in).filter(JButton.class::isInstance).map(c -> ((JButton) c).getText()).toList();
  }

  private static JButton button(Container in, String text) {
    return all(in)
        .filter(c -> c instanceof JButton b && b.getText().equals(text))
        .map(JButton.class::cast)
        .findFirst()
        .orElseThrow();
  }

  private static boolean shows(Container in, String text) {
    return all(in).anyMatch(c -> c instanceof JLabel l && l.isVisible()
        && text.equals(l.getText()));
  }

  @Test
  void theTitleScreenHasMultiplayerAboveStartGame() {
    List<String> pressed = new ArrayList<>();
    StartMenuPanel title =
        new StartMenuPanel(
            new StartMenuViewModel(),
            () -> pressed.add("multiplayer"),
            () -> pressed.add("start"),
            () -> {},
            () -> {});

    assertEquals(List.of("Multiplayer", "Start Game", "Settings", "Exit"), buttons(title));
    button(title, "Multiplayer").doClick();
    assertEquals(List.of("multiplayer"), pressed);
  }

  @Test
  void theListSaysThereIsNothingToJoinAndHasBack() {
    List<String> pressed = new ArrayList<>();
    MultiplayerMenuPanel list = new MultiplayerMenuPanel(() -> pressed.add("back"),
        id -> pressed.add("join " + id));

    assertTrue(shows(list, "No worlds to join yet."));
    assertFalse(shows(list, "Could not connect to the server."), "nothing has failed yet");
    button(list, "Back").doClick();
    assertEquals(List.of("back"), pressed);
  }

  @Test
  void theListCanSayTheServerCannotBeReached() {
    MultiplayerMenuPanel list = new MultiplayerMenuPanel(() -> {}, id -> {});
    list.showServerUnreachable(true);
    assertTrue(shows(list, "Could not connect to the server."));
    list.showServerUnreachable(false);
    assertFalse(shows(list, "Could not connect to the server."));
  }

  @Test
  void theWorldsAreListedByNameAndPlayersAndOneCanBeJoined() {
    List<String> pressed = new ArrayList<>();
    MultiplayerMenuPanel list = new MultiplayerMenuPanel(() -> {}, id -> pressed.add("join " + id));
    JButton join = button(list, "Join");
    assertFalse(join.isEnabled(), "nothing to join yet");

    list.showWorlds(List.of(new WorldInfo("w1", "fakeworld", 2), new WorldInfo("w2", "lake", 1)));

    assertFalse(shows(list, "No worlds to join yet."));
    @SuppressWarnings("unchecked")
    JList<WorldInfo> worlds =
        all(list).filter(JList.class::isInstance).map(c -> (JList<WorldInfo>) c).findFirst()
        .orElseThrow();
    assertEquals(2, worlds.getModel().getSize());
    assertEquals("fakeworld · 2 players", MultiplayerMenuPanel.describe(
        worlds.getModel().getElementAt(0)));
    assertEquals("lake · 1 player", MultiplayerMenuPanel.describe(
        worlds.getModel().getElementAt(1)));
    assertFalse(join.isEnabled(), "nothing chosen yet");
    worlds.setSelectedIndex(0);
    assertTrue(join.isEnabled());
    join.doClick();
    assertEquals(List.of("join w1"), pressed);
  }

  @Test
  void noteCanBeShownSuchAsTheHostLeaving() {
    MultiplayerMenuPanel list = new MultiplayerMenuPanel(() -> {}, id -> {});
    list.showNote("The host left the world.");
    assertTrue(shows(list, "The host left the world."));
    list.showNote("");
    assertFalse(shows(list, "The host left the world."));
  }
}
