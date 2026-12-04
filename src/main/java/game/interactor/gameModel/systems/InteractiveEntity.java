package game.interactor.gameModel.systems;

import game.interactor.gameModel.entities.EntityStats;

/**
 * Everything the interaction systems may know about an entity.
 * The systems depend on this, not on any kind of entity.
 */
public interface InteractiveEntity extends Collidable {

    /** Returns the ID that names the entity in the whole game. */
    String getId();

    /** Returns the entity's statistics, for interactions to read and change. */
    EntityStats getStats();

    /** Returns how the entity attacks at the moment. */
    Attack getAttack();

    /**
     * Knocks the entity away, quickly at first, then slowing down.
     *
     * @param x how far to the right, in pixels
     * @param y how far up, in pixels
     */
    void knockBack(double x, double y);

    /** Returns whose side the entity is on. */
    Team getTeam();
}
