package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.settings.GameSettings;
import game.interactor.gameModel.systems.EntitySystem;

/** Player entity with movement, attack, and texture-loading entry points. */
public class Player extends Entity implements PlayerActions {
    private static final long serialVersionUID = 1L;


    public Player(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.PLAYER_HP,
                GameSettings.PLAYER_ATTACK,
                GameSettings.ENTITY_RUN_COEFFICIENT,
                GameSettings.ENTITY_WALKING_SPEED
        ), id, textureLoader);
    }

    @Override
    public void startMovingForward() {
        stateManager.startMovingForward();
    }

    @Override
    public void stopMovingForward() {
        stateManager.stopMovingForward();
    }

    @Override
    public void startMovingBackward() {
        stateManager.startMovingBackward();
    }

    @Override
    public void stopMovingBackward() {
        stateManager.stopMovingBackward();
    }

    @Override
    public void startMovingLeft() {
        stateManager.startMovingLeft();
    }

    @Override
    public void stopMovingLeft() {
        stateManager.stopMovingLeft();
    }

    @Override
    public void startMovingRight() {
        stateManager.startMovingRight();
    }

    @Override
    public void stopMovingRight() {
        stateManager.stopMovingRight();
    }

    @Override
    public void startRunning() {
        stateManager.startRunning();
    }

    @Override
    public void stopRunning() {
        stateManager.stopRunning();
    }

    public boolean attack() {
        boolean accepted = stateManager.attack();
        if (accepted) {
            EntitySystem.broadcast(this, EntitySystem.Action.ATTACK);
        }
        return accepted;
    }

    @Override
    /** Player texture-loading hook. */
    public void loadTexture() {
        stateManager.loadTexture(
                "textures/player", GameSettings.PLAYER_WIDTH, GameSettings.PLAYER_HEIGHT
        );
    }

}
