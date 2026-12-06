package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.core.GameSettings;

/** Having just raised a shield: every attack is turned back on whoever makes it. */
public final class ParryState extends PositiveStatus {
    private static final long serialVersionUID = 1L;

    public ParryState() {
        this(GameSettings.PARRY_TICKS);
    }

    public ParryState(int durationTicks) {
        super(durationTicks);
    }

    @Override
    public boolean parries() {
        return true;
    }
}
