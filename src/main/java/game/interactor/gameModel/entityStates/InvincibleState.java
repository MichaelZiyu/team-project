package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.core.GameSettings;

/** Being safe from every attack, with golden light streaming from the body. */
public final class InvincibleState extends PositiveStatus {
    private static final long serialVersionUID = 1L;

    public InvincibleState() {
        this(GameSettings.INVINCIBLE_TICKS);
    }

    public InvincibleState(int durationTicks) {
        super(durationTicks);
    }

    @Override
    public boolean preventsHarm() {
        return true;
    }

    @Override
    public String getTexturePath() {
        return "textures/status/invincible";
    }
}
