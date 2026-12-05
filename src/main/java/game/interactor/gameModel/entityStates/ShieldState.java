package game.interactor.gameModel.entityStates;

import game.settings.GameSettings;

/** Standing behind a raised shield, which takes some of the damage. */
public final class ShieldState extends SystemStatus {
    private static final long serialVersionUID = 1L;

    public ShieldState() {
        this(GameSettings.PARRY_TICKS + GameSettings.SHIELD_TICKS);
    }

    public ShieldState(int durationTicks) {
        super(durationTicks);
    }

    @Override
    public boolean preventsMoving() {
        return true;
    }

    @Override
    public double getDamageShare() {
        return GameSettings.SHIELD_DAMAGE_SHARE;
    }
}
