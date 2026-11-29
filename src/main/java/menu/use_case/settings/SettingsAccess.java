package menu.use_case.settings;

/** Connects the settings use case to the application that owns these settings. */
public interface SettingsAccess {
    Settings read();

    /** Applies the supplied settings or throws if applying them fails. */
    void apply(Settings requestedSettings);
}
