package game.interactor.gameModel.entities;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Inventory;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.interactor.gameModel.systems.EntityInteractionSystem.InteractionAction;
import game.interactor.gameModel.systems.Interaction;
import game.interactor.gameModel.systems.InteractiveEntity;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.serverAccess.ServerSenderData;


import java.io.Serializable;

/** Physics body with inventory, statistics and a movement/status state manager. */
public abstract class Entity extends PhysicsBody implements Serializable, EntityObject, InteractiveEntity {
    private static final long serialVersionUID = 1L;

    EntityStats stats;

    String id;

    Inventory inventory;

    EntityStateMachine stateManager;

    private boolean dead;

    private LoadTextureBoundary textureLoader;

    public Entity(EntityStats stats, String id, LoadTextureBoundary textureLoader) {
        this.stats = stats;
        this.id = id;
        this.textureLoader = textureLoader;
        this.stateManager = new EntityStateMachine(textureLoader);
        startInteracting();
    }

    /**
     * Lets other entities interact with this one. New entities already
     * do; one loaded from a save has to start again.
     */
    public final void startInteracting() {
        InteractiveSystem.register(this);
    }

    /** Ends this entity's interactions, because it died or left the world. */
    public final void stopInteracting() {
        InteractiveSystem.unregister(this);
    }

    /**
     * Attacks the way the entity faces, standing still until the attack
     * is over. Does nothing if it is already busy attacking.
     */
    public void attack() {
        if (stateManager.startAttack()) {
            applyMovementState();
            InteractiveSystem.broadcast(new Interaction(
                    InteractionAction.ATTACK, this, stateManager.getFacing()));
        }
    }

    /**
     * Returns this entity's inventory, making an empty one if it has none yet (as in saves made
     * before inventories held anything).
     *
     * @return the inventory
     */
    public Inventory getInventory() {
        if (inventory == null) {
            inventory = new Inventory();
        }
        return inventory;
    }

    /** Checks whether this entity has died. */
    public void updateDead() {
        dead = stats.getHp() == 0;
    }

    public boolean isDead() {
        return dead;
    }

    @Override
    /** Updates physics before advancing movement and status animations. */
    public void tick() {
        super.tick();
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
                x * stats.getWalkingSpeed(),
                y * stats.getWalkingSpeed()
        });

        setVelocityCoefficient(
                stateManager.isRunning()
                        ? stats.getRunCoefficient()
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

    @Override
    public EntityStats getStats() {
        return stats;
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
