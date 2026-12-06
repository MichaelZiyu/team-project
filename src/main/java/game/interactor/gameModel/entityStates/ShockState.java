package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.core.GameSettings;

/** Being shocked by an electromagnetic blast: sparks crackle over the body, and it moves slowly. */
public final class ShockState extends NegativeStatus {
    private static final long serialVersionUID = 1L;

    public ShockState(int durationTicks) {
        super(durationTicks);
    }

    @Override
    public double getSpeedBonus() {
        return -GameSettings.SHOCK_SLOWDOWN;
    }

    @Override
    public String getTexturePath() {
        return "textures/status/shock";
    }
}
