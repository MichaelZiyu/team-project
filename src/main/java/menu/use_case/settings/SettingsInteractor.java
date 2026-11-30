package menu.use_case.settings;

import menu.use_case.settings.Settings.FrameSize;
import java.util.List;
import java.util.Objects;
import menu.use_case.settings.SettingsResult.Outcome;

/** Handles the Settings menu commands and validates a choice before applying it. */
public final class SettingsInteractor implements SettingsInputBoundary {
    private final SettingsAccess settingsAccess;
    private final List<FrameSize> frameSizes;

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
            case DynamicSettingsCommand dynamicCommand -> applySettings(dynamicCommand.requestedSettings());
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
