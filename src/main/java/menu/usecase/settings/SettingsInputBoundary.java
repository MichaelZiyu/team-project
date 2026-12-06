package menu.usecase.settings;

/** Input boundary for outer-engine menu commands. */
@FunctionalInterface
public interface SettingsInputBoundary {
  /**
   * Carries out a settings command.
   *
   * @param command the command
   * @param listener hears the result
   */
  void execute(SettingsCommand command, SettingsOutputBoundary listener);
}
