package menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import menu.usecase.settings.DynamicSettingsCommand;
import menu.usecase.settings.Settings;
import menu.usecase.settings.Settings.FrameSize;
import menu.usecase.settings.SettingsAccess;
import menu.usecase.settings.SettingsInteractor;
import menu.usecase.settings.SettingsResult;
import menu.usecase.settings.SettingsResult.Outcome;
import org.junit.jupiter.api.Test;

class SettingsFullscreenTest {

  private static final FrameSize STANDARD = new FrameSize(800, 600);
  private static final FrameSize WIDE = new FrameSize(1600, 900);

  @Test
  void settingsAreWindowedUnlessSaidOtherwise() {
    assertFalse(new Settings(STANDARD).fullscreen());
  }

  @Test
  void theChoiceSurvivesChangeOfWindowSize() {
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
