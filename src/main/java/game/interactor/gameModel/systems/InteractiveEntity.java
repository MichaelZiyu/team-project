package game.interactor.gameModel.systems;

import game.interactor.gameModel.entities.EntityStats;

/**
 * Everything the interaction systems may know about an entity.
 * The systems depend on this, not on any kind of entity.
 */
public interface InteractiveEntity extends Collidable {

    /** Returns the entity's statistics, for interactions to read and change. */
    EntityStats getStats();
}
