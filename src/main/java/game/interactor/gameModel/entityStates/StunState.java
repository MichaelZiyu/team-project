package game.interactor.gameModel.entityStates;

import game.settings.GameSettings;

/** Being unable to do anything, with stars circling over the head. */
public final class StunState extends StatusState {
    private static final long serialVersionUID = 1L;

    public StunState() {
        this(GameSettings.STUN_TICKS);
    }

    public StunState(int durationTicks) {
        super(durationTicks);
    }

    @Override
    public boolean isHarmful() {
        return true;
    }

    @Override
    public boolean preventsMoving() {
        return true;
    }

    @Override
    public boolean preventsActing() {
        return true;
    }

    @Override
    public String getTexturePath() {
        return "textures/status/stun";
    }
}
