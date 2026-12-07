package game.interactor.gamemodel.entities;

import game.interactor.gamemodel.entitystates.EntityStateMachine;
import game.interactor.gamemodel.entitystates.Grab;
import game.interactor.gamemodel.entitystates.StatusState;
import game.interactor.gamemodel.entitystates.SystemStatus;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import java.util.List;

/**
 * An entity held fast by another's grab: the statuses the grab put it under, which are all taken
 * away at once if it struggles free in time, or its holder dies meanwhile; and how far it has
 * struggled. Each grab is held anew: nothing carries over from an earlier one.
 */
public final class Hold {

  private final Grab grab;
  private final InteractiveEntity holder;
  private final List<SystemStatus> statuses;
  private int presses;
  private int ticks;

  /** How many ticks ago it last struggled; long ago if never. */
  private int ticksSincePress = Integer.MAX_VALUE / 2;

  Hold(Grab grab, InteractiveEntity holder, List<SystemStatus> statuses) {
    this.grab = grab;
    this.holder = holder;
    this.statuses = List.copyOf(statuses);
  }

  /** Returns the grab it is held by. */
  public Grab getGrab() {
    return grab;
  }

  /** Returns who holds it. */
  public InteractiveEntity getHolder() {
    return holder;
  }

  /** Returns whether it is held by someone. */
  boolean isHeldBy(Collidable other) {
    return holder == other;
  }

  /** Returns whether it may still break free: its time to has not run out. */
  public boolean canStruggle() {
    return ticks < grab.getEscapeTicks();
  }

  /** Struggles once, as the shield key is pressed, while it may still break free. */
  void struggle() {
    if (canStruggle()) {
      presses++;
      ticksSincePress = 0;
    }
  }

  /** Returns whether it has struggled enough to break free. */
  boolean isBrokenFree() {
    return presses >= grab.getEscapePresses();
  }

  /** Returns how far it has struggled towards breaking free, from 0 to 1. */
  public double getProgress() {
    return Math.min(1, presses / (double) grab.getEscapePresses());
  }

  /** Returns how many ticks ago it last struggled. */
  public int getTicksSincePress() {
    return ticksSincePress;
  }

  /**
   * Counts a tick held.
   *
   * @return whether its time to break free ran out just now
   */
  boolean tick() {
    ticks++;
    if (ticksSincePress < Integer.MAX_VALUE / 2) {
      ticksSincePress++;
    }
    return ticks == grab.getEscapeTicks();
  }

  /**
   * Returns whether it no longer holds: its holder died while it might still break free, or
   * none of its statuses is left on the entity, as they ran out or were taken away.
   *
   * @param current the statuses the entity is under now
   */
  boolean isOver(List<StatusState> current) {
    return canStruggle() && holder.getStats().getHp() <= 0
        || statuses.stream().noneMatch(current::contains);
  }

  /**
   * Takes away every status it put the entity under, at once.
   *
   * @param held the held entity's states
   */
  void release(EntityStateMachine held) {
    statuses.forEach(held::removeStatus);
  }
}
