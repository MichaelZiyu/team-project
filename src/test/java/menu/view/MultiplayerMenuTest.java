package menu.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JLabel;
import menu.interface_adapter.start_menu.StartMenuViewModel;
import org.junit.jupiter.api.Test;

class MultiplayerMenuTest {

  private static Stream<Component> all(Container in) {
    return Stream.of(in.getComponents())
        .flatMap(c -> Stream.concat(Stream.of(c), c instanceof Container k ? all(k) : Stream.empty()));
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
    return all(in).anyMatch(c -> c instanceof JLabel l && l.isVisible() && text.equals(l.getText()));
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
    MultiplayerMenuPanel list = new MultiplayerMenuPanel(() -> pressed.add("back"));

    assertTrue(shows(list, "No worlds to join yet."));
    assertFalse(shows(list, "Could not connect to the server."), "nothing has failed yet");
    button(list, "Back").doClick();
    assertEquals(List.of("back"), pressed);
  }

  @Test
  void theListCanSayTheServerCannotBeReached() {
    MultiplayerMenuPanel list = new MultiplayerMenuPanel(() -> {});
    list.showServerUnreachable(true);
    assertTrue(shows(list, "Could not connect to the server."));
    list.showServerUnreachable(false);
    assertFalse(shows(list, "Could not connect to the server."));
  }
}
