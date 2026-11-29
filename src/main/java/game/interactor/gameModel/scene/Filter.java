package game.interactor.gameModel.scene;

import game.interactor.World;

/** Scene extension point for visual filters. Its update is currently empty. */
public class Filter extends Scene {

    @Override
    /** Reserved filter update hook. Currently performs no work. */
    public void tick(World world) {
    }
}
