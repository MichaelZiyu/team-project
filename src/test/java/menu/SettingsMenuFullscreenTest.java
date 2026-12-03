package menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import menu.use_case.settings.DynamicSettingsCommand;
import menu.use_case.settings.Settings;
import menu.use_case.settings.Settings.FrameSize;
import menu.use_case.settings.SettingsCommand;
import menu.use_case.settings.SettingsResult;
import menu.use_case.settings.SettingsResult.Outcome;
import menu.view.SettingsMenuPanel;
import org.junit.jupiter.api.Test;

class SettingsMenuFullscreenTest {

  private static final FrameSize STANDARD = new FrameSize(800, 600);
  private static final FrameSize WIDE = new FrameSize(1600, 900);

  private final List<SettingsCommand> sent = new ArrayList<>();
  private Settings answer = new Settings(STANDARD);

  /** A settings screen whose use case records what it is sent and answers with {@link #answer}. */
  private SettingsMenuPanel screen() {
    return new SettingsMenuPanel(
        (command, listener) -> {
          sent.add(command);
          listener.onSettingsResult(new SettingsResult(Outcome.OPENED, answer));
        },
        List.of(STANDARD, WIDE),
        () -> {},
        () -> {});
  }

  private static <T extends Component> T find(Container in, Class<T> type, String text) {
    for (Component child : in.getComponents()) {
      if (type.isInstance(child)
          && (text == null || text.equals(((javax.swing.AbstractButton) child).getText()))) {
        return type.cast(child);
      }
      if (child instanceof Container container) {
        T found = find(container, type, text);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  @Test
  void tickingFullscreenAndApplyingSendsTheChoice() {
    SettingsMenuPanel screen = screen();
    screen.openSettings();
    find(screen, JCheckBox.class, null).setSelected(true);

    find(screen, JButton.class, "Apply").doClick();

    Settings requested = ((DynamicSettingsCommand) sent.getLast()).requestedSettings();
    assertTrue(requested.fullscreen());
    assertEquals(STANDARD, requested.frameSize(), "the window size goes along unchanged");
  }

  @Test
  void theCheckboxShowsTheAppliedChoice() {
    answer = new Settings(WIDE, true);
    SettingsMenuPanel screen = screen();

    screen.openSettings();

    assertTrue(find(screen, JCheckBox.class, null).isSelected());
  }
}
