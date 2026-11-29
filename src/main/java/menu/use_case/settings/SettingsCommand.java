package menu.use_case.settings;

/** A command submitted by an outer-engine view. */
public abstract sealed class SettingsCommand permits StaticSettingsCommand, DynamicSettingsCommand {
}
