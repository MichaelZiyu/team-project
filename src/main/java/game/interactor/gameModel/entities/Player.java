package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.settings.GameSettings;

/** A player: the one played on this computer, or another. */
public class Player extends Entity implements PlayerActions {
    private static final long serialVersionUID = 1L;

    /** Whether this is the player played on this computer. */
    private transient boolean local;

    public Player(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.PLAYER_HP,
                GameSettings.PLAYER_ATTACK,
                GameSettings.ENTITY_RUN_COEFFICIENT,
                GameSettings.ENTITY_WALKING_SPEED
        ), id, textureLoader);
    }

    /** Marks this as the player played on this computer. */
    public void setLocal() {
        local = true;
    }

    /** Collisions move only this computer's own player: the others' computers move them. */
    @Override
    public boolean isPushable() {
        return local;
    }

    @Override
    public int getWidth() {
        return GameSettings.PLAYER_WIDTH;
    }

    @Override
    public int getHeight() {
        return GameSettings.PLAYER_HEIGHT;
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

    @Override
    /** Player texture-loading hook. */
    public void loadTexture() {
        stateManager.loadTexture(
                "textures/player", getWidth(), getHeight()
        );
    }

}
