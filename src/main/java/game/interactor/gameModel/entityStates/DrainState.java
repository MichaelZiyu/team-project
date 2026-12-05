package game.interactor.gameModel.entityStates;

import game.settings.GameSettings;

/** Losing life to dark magic: one hp every {@link GameSettings#DRAIN_TICKS_PER_HP} ticks. */
public final class DrainState extends StatusState {
    private static final long serialVersionUID = 1L;

    public DrainState(int durationTicks) {
        super(durationTicks);
    }

    @Override
    public boolean isHarmful() {
        return true;
    }

    @Override
    public double getHpLossPerTick() {
        return 1.0 / GameSettings.DRAIN_TICKS_PER_HP;
    }

    @Override
    public String getTexturePath() {
        return "textures/status/drain";
    }
}
