package menu.usecase.settings;

/** Receives the outcome of an outer-engine menu command. */
@FunctionalInterface
public interface SettingsOutputBoundary {
  /**
   * Shows the result of a settings command.
   *
   * @param result the result
   */
  void onSettingsResult(SettingsResult result);
}
