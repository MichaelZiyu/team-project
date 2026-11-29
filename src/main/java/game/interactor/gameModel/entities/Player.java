package game.interactor.gameModel.entities;

/** Player entity whose texture-loading hook is currently unimplemented. */
public class Player extends Entity{

    @Override
    /** Player texture-loading hook. Currently performs no work. */
    public void loadTexture() {
        {};
    }

}
