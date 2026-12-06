package menu.usecase.settings;

import java.util.Objects;

/** An Apply command carrying the settings selected in the menu. */
public final class DynamicSettingsCommand extends SettingsCommand {
  private final Settings requestedSettings;

  /**
   * Creates a command to apply settings.
   *
   * @param requestedSettings the settings
   */
  public DynamicSettingsCommand(Settings requestedSettings) {
    this.requestedSettings = Objects.requireNonNull(requestedSettings);
  }

  /**
   * Returns the settings to apply.
   *
   * @return the settings
   */
  public Settings requestedSettings() {
    return requestedSettings;
  }
}
