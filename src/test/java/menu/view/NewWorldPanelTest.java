package menu.view;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JTextField;
import menu.interface_adapter.new_world.NewWorldViewModel;
import org.junit.jupiter.api.Test;

class NewWorldPanelTest {

  private final NewWorldViewModel model = new NewWorldViewModel();
  private final List<String> created = new ArrayList<>();
  private int backs;
  private final NewWorldPanel panel =
      new NewWorldPanel(model, (name, seed) -> created.add(name + "|" + seed), () -> backs++);

  private JTextField field(String name) {
    return Components.find(panel, JTextField.class, field -> name.equals(field.getName()));
  }

  @Test
  void itStartsAsAnUntitledWorldWithNoSeed() {
    field("worldName").setText("Farm");
    field("seed").setText("5");
    panel.reset();
    assertEquals("Untitled World", field("worldName").getText());
    assertEquals("", field("seed").getText());
  }

  @Test
  void randomizeFillsTheSeedWithANumber() {
    Components.button(panel, "Randomize seed").doClick();
    String seed = field("seed").getText();
    assertFalse(seed.isEmpty());
    assertDoesNotThrow(() -> Long.parseLong(seed));
  }

  @Test
  void createWorldPassesWhatWasTyped() {
    field("worldName").setText("Farm");
    field("seed").setText("hello");
    Components.button(panel, "Create World").doClick();
    assertEquals(List.of("Farm|hello"), created);
  }

  @Test
  void backGoesBack() {
    Components.button(panel, "Back").doClick();
    assertEquals(1, backs);
  }

  @Test
  void whileCreatingTheButtonsAreOff() {
    model.setCreating(true);
    assertFalse(Components.button(panel, "Creating…").isEnabled());
    assertFalse(Components.button(panel, "Back").isEnabled());
    assertFalse(Components.button(panel, "Randomize seed").isEnabled());
    model.setCreating(false);
    assertTrue(Components.button(panel, "Create World").isEnabled());
  }

  @Test
  void theStatusLineShowsMessages() {
    model.setMessage("Could not create the world.");
    assertTrue(Components.all(panel).stream().anyMatch(each -> each instanceof JLabel label
        && "Could not create the world.".equals(label.getText())));
  }
}
