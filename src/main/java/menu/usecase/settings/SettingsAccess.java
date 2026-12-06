package menu.usecase.settings;

/** Connects the settings use case to the application that owns these settings. */
public interface SettingsAccess {
  /**
   * Returns the settings now.
   *
   * @return the settings
   */
  Settings read();

  /** Applies the supplied settings or throws if applying them fails. */
  void apply(Settings requestedSettings);
}
