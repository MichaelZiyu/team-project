package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Inventory;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.serverAccess.ServerSenderData;
import game.settings.GameSettings;


import java.io.Serializable;

/** Physics body with inventory, statistics and a movement/status state manager. */
public abstract class Entity extends PhysicsBody implements Serializable, EntityObject{
    private static final long serialVersionUID = 1L;

    EntityStats stats;

    String id;

    Inventory inventory;

    EntityStateMachine stateManager;

    private LoadTextureBoundary textureLoader;

    public Entity(EntityStats stats, String id, LoadTextureBoundary textureLoader) {
        this.stats = stats;
        this.id = id;
        this.textureLoader = textureLoader;
        this.stateManager = new EntityStateMachine(textureLoader);
    }

    @Override
    /** Attacks freeze the entire simulation step, including their final tick. */
    public void tick() {
        if (!stateManager.isAttacking()) {
            super.tick();
        }
        stateManager.tick();
        applyMovementState();
    }

    /**
     * Converts the current movement state into physical velocity.
     * Diagonal movement is normalized to maintain a constant speed.
     */
    private void applyMovementState() {
        double x = stateManager.getHorizontalDirection();
        double y = -stateManager.getVerticalDirection();

        double length = Math.hypot(x, y);

        if (length > 0) {
            x /= length;
            y /= length;
        }

        setVelocity(new double[]{
                x * GameSettings.ENTITY_WALKING_SPEED,
                y * GameSettings.ENTITY_WALKING_SPEED
        });

        setVelocityCoefficient(
                stateManager.isRunning()
                        ? GameSettings.ENTITY_RUN_COEFFICIENT
                        : 1.0
        );
    }

    /** Initializes the textures needed to display this entity. */
    public abstract void loadTexture();


    public void setTextureLoader(LoadTextureBoundary loader) {
        this.textureLoader = loader;
        this.stateManager.setTextureLoader(loader);
    }

    @Override
    public String getId() {
        return id;
    }

    /**
     * Returns the entity's movement and animation state, such as which
     * way it is trying to go.
     *
     * @return the entity's state machine
     */
    public EntityStateMachine getStateMachine() {
        return stateManager;
    }

    public Texture getTexture() {
        return stateManager.getTexture();
    }
}
