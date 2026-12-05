package game.interactor.gameModel.entityStates;

/** A boon an entity has for a while, such as being invincible. Nothing takes it away early. */
public abstract non-sealed class PositiveStatus extends StatusState {
    private static final long serialVersionUID = 1L;

    protected PositiveStatus(int durationTicks) {
        super(durationTicks);
    }

    @Override
    public final boolean isHarmful() {
        return false;
    }
}
