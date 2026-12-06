package menu.usecase.settings;

import java.util.List;
import java.util.Objects;
import menu.usecase.settings.Settings.FrameSize;
import menu.usecase.settings.SettingsResult.Outcome;

/** Handles the Settings menu commands and validates a choice before applying it. */
public final class SettingsInteractor implements SettingsInputBoundary {
  private final SettingsAccess settingsAccess;
  private final List<FrameSize> frameSizes;

  /**
   * Creates the use case.
   *
   * @param settingsAccess reads and applies the settings
   * @param frameSizes the window sizes that may be chosen
   */
  public SettingsInteractor(SettingsAccess settingsAccess, List<FrameSize> frameSizes) {
    this.settingsAccess = Objects.requireNonNull(settingsAccess);
    this.frameSizes = List.copyOf(frameSizes);
  }

  @Override
  public void execute(SettingsCommand command, SettingsOutputBoundary listener) {
    Objects.requireNonNull(listener);
    Outcome outcome = switch (command) {
      case StaticSettingsCommand staticCommand -> switch (staticCommand.action()) {
        case OPEN_SETTINGS -> Outcome.OPENED;
        case BACK -> Outcome.BACK;
      };
      case DynamicSettingsCommand dynamicCommand ->
          applySettings(dynamicCommand.requestedSettings());
    };
    listener.onSettingsResult(new SettingsResult(outcome, settingsAccess.read()));
  }

  private Outcome applySettings(Settings requestedSettings) {
    if (!frameSizes.contains(requestedSettings.frameSize())) {
      return Outcome.UNSUPPORTED_FRAME_SIZE;
    }
    try {
      settingsAccess.apply(requestedSettings);
      return Outcome.APPLIED;
    } catch (RuntimeException failure) {
      return Outcome.APPLY_FAILED;
    }
  }
}
