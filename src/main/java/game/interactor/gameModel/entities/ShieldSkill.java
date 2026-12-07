package game.interactor.gamemodel.entities;

import game.interactor.gamemodel.entitystates.EntityStateMachine;
import game.interactor.gamemodel.entitystates.ParryState;
import game.interactor.gamemodel.entitystates.ShieldState;
import game.settings.GameSettings;

/**
 * The skill of holding up a shield: it turns attacks back the moment it is raised, and only then,
 * once; after that it only takes some of their damage, until it is lowered or gets too heavy.
 * Whenever it is lowered it cannot be raised for a while, so a new parry takes a new raise after
 * that rest. It can be raised at any time otherwise, even in the middle of an attack.
 */
final class ShieldSkill {

  /** The pose of holding the shield up, as everyone sees it. */
  static final String POSE = "shield";

  /** The pose of the shield's parry, flashing, held only while it lasts as it is raised. */
  static final String PARRY_POSE = "parry";

  private final EntityStateMachine user;

  /** What the raised shield does; null while it is not raised. */
  private ShieldState shield;
  private ParryState parry;

  private int cooldown;

  ShieldSkill(EntityStateMachine user) {
    this.user = user;
  }

  /**
   * Raises the shield at once, ending any attack and setting any charge aside, unless something
   * keeps the user from acting or it is still resting from the last time.
   *
   * @return whether it was raised
   */
  boolean raise() {
    if (shield != null || cooldown > 0 || !user.canUseShield()) {
      return false;
    }
    user.keepChargeAside(); // Not lost: charging again goes on from there.
    if (!user.takePose(PARRY_POSE)) {
      return false;
    }
    shield = new ShieldState(GameSettings.SHIELD_TICKS);
    parry = new ParryState(GameSettings.PARRY_TICKS);
    user.addStatus(shield);
    user.addStatus(parry);
    return true;
  }

  /** Lowers the shield, if it is raised. */
  void lower() {
    if (shield != null) {
      user.removeStatus(shield);
      if (parry != null) {
        user.removeStatus(parry);
        parry = null;
      }
      user.endPose();
      shield = null;
      cooldown = GameSettings.SHIELD_COOLDOWN;
    }
  }

  /**
   * Ends the parry, once it has turned an attack back or its moment is over: the shield stays
   * up, only blocking, seen held still rather than flashing.
   */
  void endParried() {
    if (parry == null) {
      return;
    }
    user.removeStatus(parry);
    parry = null;
    if (shield != null && user.isPosing(PARRY_POSE)) {
      user.takePose(POSE);
    }
  }

  /**
   * Returns how much of the rest the shield still needs before it can be raised again, from 1, as
   * it is lowered, to 0, ready.
   */
  double getCooldownLeft() {
    return cooldown / (double) GameSettings.SHIELD_COOLDOWN;
  }

  /**
   * Returns how much longer the raised shield can be held up, from 1, as it is raised, to 0, too
   * heavy; 0 while it is not raised.
   */
  double getTimeLeft() {
    return shield == null ? 0 : shield.getRemainingTicks() / (double) GameSettings.SHIELD_TICKS;
  }

  /** Returns whether someone is seen holding a shield up, parrying with it or not. */
  static boolean isSeenRaised(EntityStateMachine seen) {
    return seen.isPosing(POSE) || seen.isPosing(PARRY_POSE);
  }

  void tick() {
    if (cooldown > 0) {
      cooldown--;
    }
    if (shield != null && (shield.isOver() || !user.canUseShield())) {
      lower(); // Too heavy, or something such as a bind keeps it down.
    } else if (parry != null && parry.isOver()) {
      endParried();
    }
  }
}
