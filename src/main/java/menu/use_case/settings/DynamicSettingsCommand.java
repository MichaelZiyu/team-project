package menu.use_case.settings;

import java.util.Objects;

/** An Apply command carrying the settings selected in the menu. */
public final class DynamicSettingsCommand extends SettingsCommand {
    private final Settings requestedSettings;

    public DynamicSettingsCommand(Settings requestedSettings) {
        this.requestedSettings = Objects.requireNonNull(requestedSettings);
    }

    public Settings requestedSettings() {
        return requestedSettings;
    }
}
