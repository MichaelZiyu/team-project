package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.core.GameSettings;

/** Being unable to do anything, with stars circling over the head. */
public final class StunState extends NegativeStatus {
    private static final long serialVersionUID = 1L;

    public StunState() {
        this(GameSettings.STUN_TICKS);
    }

    public StunState(int durationTicks) {
        super(durationTicks);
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
