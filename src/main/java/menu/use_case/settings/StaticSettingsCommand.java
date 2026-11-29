package menu.use_case.settings;

/** A menu command with no player-supplied value. */
public final class StaticSettingsCommand extends SettingsCommand {
    enum Action {
        OPEN_SETTINGS,
        BACK
    }

    public static final StaticSettingsCommand OPEN_SETTINGS = new StaticSettingsCommand(Action.OPEN_SETTINGS);
    public static final StaticSettingsCommand BACK = new StaticSettingsCommand(Action.BACK);

    private final Action action;

    private StaticSettingsCommand(Action action) {
        this.action = action;
    }

    Action action() {
        return action;
    }
}
