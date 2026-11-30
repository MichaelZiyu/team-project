package menu.use_case.settings;

/** Input boundary for outer-engine menu commands. */
@FunctionalInterface
public interface SettingsInputBoundary {
    void execute(SettingsCommand command, SettingsOutputBoundary listener);
}
