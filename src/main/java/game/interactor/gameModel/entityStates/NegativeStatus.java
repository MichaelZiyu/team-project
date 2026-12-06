package game.interactor.gameModel.entityStates;

/**
 * Harm that someone put on an entity, such as a stun or a burn: being purified takes it away, and
 * keeps it off.
 */
public abstract non-sealed class NegativeStatus extends StatusState {
    private static final long serialVersionUID = 1L;

    protected NegativeStatus(int durationTicks) {
        super(durationTicks);
    }

    @Override
    public final boolean isHarmful() {
        return true;
    }
}
