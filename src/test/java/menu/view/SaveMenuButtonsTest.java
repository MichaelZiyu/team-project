package menu.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import menu.interface_adapter.save_list.SaveListViewModel;
import org.junit.jupiter.api.Test;

class SaveMenuButtonsTest {

  private final SaveListViewModel model = new SaveListViewModel();
  private final List<String> deleted = new ArrayList<>();
  private int creates;
  private final SaveMenuPanel panel =
      new SaveMenuPanel(model, key -> {}, () -> {}, () -> creates++, deleted::add);

  private void click(String text) {
    JButton button = Components.find(panel, JButton.class,
        each -> text.equals(each.getText()) && Components.shown(each, panel));
    button.doClick();
  }

  private boolean says(String text) {
    return Components.all(panel).stream().anyMatch(each -> each instanceof JLabel label
        && text.equals(label.getText()) && Components.shown(label, panel));
  }

  @Test
  void theFourButtonsAreInOrder() {
    assertEquals(List.of("Back", "Delete World", "Create New World", "Load"),
        Components.shownButtonTexts(panel));
  }

  @Test
  void createNewWorldOpensTheNewWorldScreen() {
    click("Create New World");
    assertEquals(1, creates);
  }

  @Test
  void deleteAsksOnTheScreenItselfFirst() {
    model.setOptions(List.of(new SaveListViewModel.Option("farm", "Farm")));
    click("Delete World");
    assertTrue(says("Delete 'Farm'? This can't be undone."));
    assertEquals(List.of("Cancel", "Delete"), Components.shownButtonTexts(panel));
    assertEquals(List.of(), deleted);
  }

  @Test
  void cancelDeletesNothingAndPutsTheButtonsBack() {
    model.setOptions(List.of(new SaveListViewModel.Option("farm", "Farm")));
    click("Delete World");
    click("Cancel");
    assertEquals(List.of(), deleted);
    assertFalse(says("Delete 'Farm'? This can't be undone."));
    assertEquals(List.of("Back", "Delete World", "Create New World", "Load"),
        Components.shownButtonTexts(panel));
  }

  @Test
  void confirmingDeletesTheSelectedSave() {
    model.setOptions(List.of(new SaveListViewModel.Option("farm", "Farm")));
    click("Delete World");
    click("Delete");
    assertEquals(List.of("farm"), deleted);
    assertEquals(List.of("Back", "Delete World", "Create New World", "Load"),
        Components.shownButtonTexts(panel));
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
    assertTrue(says("Could not save the world."));
  }
}
