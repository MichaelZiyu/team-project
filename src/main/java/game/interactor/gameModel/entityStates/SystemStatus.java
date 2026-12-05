package game.interactor.gameModel.entityStates;

/**
 * One of the game's own rules about an entity, such as being slowed in water or held still behind a
 * raised shield. It is not harm anyone put on it, so purifying never lifts it: only the game does,
 * when it runs out or no longer holds.
 */
public abstract non-sealed class SystemStatus extends StatusState {
    private static final long serialVersionUID = 1L;

    protected SystemStatus(int durationTicks) {
        super(durationTicks);
    }

    @Override
    public final boolean isHarmful() {
        return false;
    }
}
