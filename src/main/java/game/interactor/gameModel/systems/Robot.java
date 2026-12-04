package game.interactor.gameModel.systems;

/** Something that decides for itself what to do. */
public interface Robot {

    /**
     * Acts for one tick, and decides what to do next.
     *
     * @param player this computer's player, to react to
     */
    void act(InteractiveEntity player);
}
