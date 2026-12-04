package game.interactor.gameModel.entityStates;

import game.settings.GameSettings;

/** Being safe from every attack, with golden light streaming from the body. */
public final class InvincibleState extends StatusState {
    private static final long serialVersionUID = 1L;

    public InvincibleState() {
        super(GameSettings.INVINCIBLE_TICKS);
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
