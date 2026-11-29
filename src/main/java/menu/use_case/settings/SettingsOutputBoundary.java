package menu.use_case.settings;

/** Receives the outcome of an outer-engine menu command. */
@FunctionalInterface
public interface SettingsOutputBoundary {
    void onSettingsResult(SettingsResult result);

    default void onQuit() {
    }
}
