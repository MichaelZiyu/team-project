package game.interactor.gameModel.entityStates;

/**
 * Being purified: every harmful status is taken away, and no new one stays, for as long as this
 * lasts. Only statuses declared harmful are purified; see {@link StatusState}.
 */
public final class PurifyState extends PositiveStatus {
    private static final long serialVersionUID = 1L;

    public PurifyState(int durationTicks) {
        super(durationTicks);
    }

    @Override
    public boolean purifies() {
        return true;
    }

    @Override
    public String getTexturePath() {
        return "textures/status/purify";
    }
}
