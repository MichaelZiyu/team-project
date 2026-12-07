package game.interactor.gamemodel.systems.systemboundaries;

import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.entities.EntityStats;
import game.interactor.gamemodel.entitystates.Grab;
import game.interactor.gamemodel.entitystates.StatusState;
import game.interactor.gamemodel.entitystates.StatusType;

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

  /** Returns how many hp the entity takes off every physical hit; it still loses at least 1. */
  default int getDefense() {
    return 0;
  }

  /** Returns what percentage of every magic hit the entity takes off. */
  default int getMagicResist() {
    return 0;
  }

  /** Hurts the entity by as much damage as got past its defense or magic resist. */
  void takeDamage(int damage);

  /** Returns whether the entity turns attacks back on whoever makes them. */
  boolean isParrying();

  /** Returns whether attacks do nothing to the entity. */
  boolean isInvincible();

  /**
   * Returns whether something such as a raised shield blocks attacks on the entity: it is then
   * harder to hurt, cannot be grabbed, and takes no status from a blow.
   */
  default boolean isBlocking() {
    return false;
  }

  /**
   * Returns whether the entity holds a shield up, to block or to parry, as every computer sees
   * it: its own decides that by its statuses, the others by the shield they see it hold.
   */
  default boolean isShieldRaised() {
    return isBlocking() || isParrying();
  }

  /** Rewards the entity for killing another. */
  void gainExp(int amount);

  /** Returns how much experience killing the entity is worth: its maximum hp, usually. */
  default int getKillExp() {
    return getStats().getMaxHp();
  }

  /**
   * Rewards the entity for parrying an attack. The attacker is stunned whatever the entity
   * does here.
   */
  default void parried() {
  }

  /** Puts the entity under a status, along with those it is under already. */
  void addStatus(StatusState status);

  /**
   * Puts the entity under a status at once here, and tells every other computer to, as it
   * takes them a while to hear.
   *
   * @param type the kind of status
   * @param ticks how long it lasts
   */
  void giveStatus(StatusType type, int ticks);

  /** Makes a sound, which everyone near hears, on every computer. */
  void makeSound(Sound sound);

  /**
   * Is held fast by another's grab: put under the statuses the grab is made of, held in front of
   * the holder, until it struggles free or they run out. One held already is held no more.
   *
   * @param holder who grabs it
   * @param grab how
   */
  void grabbedBy(InteractiveEntity holder, Grab grab);

  /** Returns whether another's grab holds the entity now. */
  boolean isGrabbed();

  /**
   * Returns whether others may go after the entity, aim at it or attack it: only while it is
   * alive and can be touched. No mob ever goes after one with no hp left.
   */
  default boolean isTargetable() {
    return isCollidable() && getStats().getHp() > 0;
  }
}
