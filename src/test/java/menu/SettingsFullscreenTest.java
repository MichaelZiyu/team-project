package menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import menu.use_case.settings.DynamicSettingsCommand;
import menu.use_case.settings.Settings;
import menu.use_case.settings.Settings.FrameSize;
import menu.use_case.settings.SettingsAccess;
import menu.use_case.settings.SettingsInteractor;
import menu.use_case.settings.SettingsResult;
import menu.use_case.settings.SettingsResult.Outcome;
import org.junit.jupiter.api.Test;

class SettingsFullscreenTest {

  private static final FrameSize STANDARD = new FrameSize(800, 600);
  private static final FrameSize WIDE = new FrameSize(1600, 900);

  @Test
  void settingsAreWindowedUnlessSaidOtherwise() {
    assertFalse(new Settings(STANDARD).fullscreen());
  }

  @Test
  void theChoiceSurvivesAChangeOfWindowSize() {
    Settings settings = new Settings(STANDARD).withFullscreen(true).withFrameSize(WIDE);
    assertTrue(settings.fullscreen());
    assertEquals(WIDE, settings.frameSize());
  }

  @Test
  void theInteractorPassesTheChoiceOnAndReportsIt() {
    List<Settings> applied = new ArrayList<>();
    SettingsAccess access =
        new SettingsAccess() {
          private Settings current = new Settings(STANDARD);

          @Override
          public Settings read() {
            return current;
          }

          @Override
          public void apply(Settings requested) {
            applied.add(requested);
            current = requested;
          }
        };
    List<SettingsResult> results = new ArrayList<>();

    new SettingsInteractor(access, List.of(STANDARD, WIDE))
        .execute(new DynamicSettingsCommand(new Settings(WIDE, true)), results::add);

    assertTrue(applied.getFirst().fullscreen(), "the window is told to fill the screen");
    assertEquals(Outcome.APPLIED, results.getFirst().outcome());
    assertTrue(results.getFirst().appliedSettings().fullscreen(), "and the screen hears so");
  }
}
