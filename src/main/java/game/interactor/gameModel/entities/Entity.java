package game.interactor.gameModel.entities;

import game.interactor.gameModel.Inventory;
import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.serverAccess.NetworkSerializable;
import game.serverAccess.ServerSenderData;
import game.settings.GameSettings;

import java.io.Serializable;

/** Physics body with inventory, statistics and a movement/status state manager. */
public abstract class Entity extends PhysicsBody implements Serializable, EntityObject{
    private static final long serialVersionUID = 1L;

    EntityStats stats;

    Inventory inventory;

    double runCoefficient = GameSettings.ENTITY_RUN_COEFFICIENT;

    EntityStateMachine stateManager = new EntityStateMachine();

    @Override
    /** Updates physics before advancing movement and status animations. */
    public void tick() {
        super.tick();
        stateManager.tick();
    }

    /** Initializes the textures needed to display this entity. */
    public abstract void loadTexture();

    @Override
    public EntityStats getStats() {
        return stats;
    }

    @Override
    public void setStats(EntityStats stats) {
        this.stats = stats;
    }
}
