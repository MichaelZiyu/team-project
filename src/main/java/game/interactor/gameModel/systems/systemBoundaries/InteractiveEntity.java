package game.interactor.gameModel.systems.systemBoundaries;

import game.interactor.gameModel.Sound;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entityStates.StatusState;

/**
 * Everything the interaction systems may know about an entity.
 * The systems depend on this, not on any kind of entity.
 */
public interface InteractiveEntity extends Collidable {

    /** Returns the ID that names the entity in the whole game. */
    String getId();

    /** Returns the entity's statistics. */
    EntityStats getStats();

    /** Returns whose side the entity is on. */
    Team getTeam();

    /** Hurts the entity, less if something such as a shield protects it. */
    void takeDamage(int damage);

    /** Returns whether the entity turns attacks back on whoever makes them. */
    boolean isParrying();

    /** Returns whether attacks do nothing to the entity. */
    boolean isInvincible();

    /** Rewards the entity for killing another. */
    void gainExp(int amount);

    /** Puts the entity under a status, along with those it is under already. */
    void addStatus(StatusState status);

    /** Makes a sound, which everyone near hears, on every computer. */
    void makeSound(Sound sound);
}
