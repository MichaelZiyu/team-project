package menu.use_case.settings;

/** The outcome and applied settings returned to the menu. */
public record SettingsResult(Outcome outcome, Settings appliedSettings) {
    public enum Outcome {
        OPENED,
        APPLIED,
        BACK,
        UNSUPPORTED_FRAME_SIZE,
        APPLY_FAILED
    }
}
