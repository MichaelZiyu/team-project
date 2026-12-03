package menu.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import menu.interface_adapter.save_list.SaveListViewModel;
import org.junit.jupiter.api.Test;

class SaveMenuButtonsTest {

  private final SaveListViewModel model = new SaveListViewModel();
  private final List<String> deleted = new ArrayList<>();
  private final List<String> asked = new ArrayList<>();
  private boolean confirm;
  private int creates;
  private final SaveMenuPanel panel = new SaveMenuPanel(model, key -> {}, () -> {},
      () -> creates++, deleted::add, name -> {
        asked.add(name);
        return confirm;
      });

  @Test
  void theFourButtonsAreInOrder() {
    assertEquals(List.of("Back", "Delete World", "Create New World", "Load"),
        Components.buttonTexts(panel));
  }

  @Test
  void createNewWorldOpensTheNewWorldScreen() {
    Components.button(panel, "Create New World").doClick();
    assertEquals(1, creates);
  }

  @Test
  void deleteAsksFirstAndDoesNothingIfCancelled() {
    model.setOptions(List.of(new SaveListViewModel.Option("farm", "Farm")));
    confirm = false;
    Components.button(panel, "Delete World").doClick();
    assertEquals(List.of("Farm"), asked);
    assertEquals(List.of(), deleted);
  }

  @Test
  void deleteConfirmedDeletesTheSelectedSave() {
    model.setOptions(List.of(new SaveListViewModel.Option("farm", "Farm")));
    confirm = true;
    Components.button(panel, "Delete World").doClick();
    assertEquals(List.of("farm"), deleted);
  }

  @Test
  void withNoSavesDeleteIsOff() {
    model.setOptions(List.of());
    assertFalse(Components.button(panel, "Delete World").isEnabled());
    model.setOptions(List.of(new SaveListViewModel.Option("farm", "Farm")));
    assertTrue(Components.button(panel, "Delete World").isEnabled());
  }

  @Test
  void theStatusLineShowsTheListsMessages() {
    model.setMessage("Could not save the world.");
    assertTrue(Components.all(panel).stream().anyMatch(each -> each instanceof JLabel label
        && "Could not save the world.".equals(label.getText())));
  }
}
