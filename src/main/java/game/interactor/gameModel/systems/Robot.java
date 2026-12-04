package game.interactor.gameModel.systems;

/** Something that decides for itself what to do. */
public interface Robot {

    /**
     * Acts for one tick, and decides what to do next.
     *
     * @param player the nearest player, to react to
     */
    void act(InteractiveEntity player);
}
