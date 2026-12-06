package menu.usecase.settings;

/** The outcome and applied settings returned to the menu. */
public record SettingsResult(Outcome outcome, Settings appliedSettings) {
  /** What came of a settings command. */
  public enum Outcome {
    OPENED,
    APPLIED,
    BACK,
    UNSUPPORTED_FRAME_SIZE,
    APPLY_FAILED
  }
}
