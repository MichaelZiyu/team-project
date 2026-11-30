package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Inventory;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.serverAccess.NetworkSerializable;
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
    /** Updates physics before advancing movement and status animations. */
    public void tick() {
        super.tick();
        stateManager.tick();
        applyMovementState();
    }

    private double movementSpeed = 2.0;
    private double runningCoefficient = 2.0;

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
                x * movementSpeed,
                y * movementSpeed
        });

        setVelocityCoefficient(
                stateManager.isRunning()
                        ? runningCoefficient
                        : 1.0
        );
    }

    /** Initializes the textures needed to display this entity. */
    public abstract void loadTexture();


    @Override
    public String getId() {
        return id;
    }

    public Texture getTexture() {
        return stateManager.getTexture();
    }
}
