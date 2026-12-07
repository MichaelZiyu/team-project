package game.interactor.gamemodel.entitystates;

import java.util.function.IntFunction;

/**
 * The kinds of statuses, for a computer to put entities under the ones it is told about. How
 * long each lasts is up to whoever puts an entity under it.
 */
public enum StatusType {
  STUN(StunState::new),
  PARRY(ParryState::new),
  SHIELD(ShieldState::new),
  INVINCIBLE(InvincibleState::new),
  PURIFY(PurifyState::new),
  BIND(BindState::new),
  DRAIN(DrainState::new),
  BURN(BurnState::new),
  SHOCK(ShockState::new),
  BREAK_FREE(BreakFreeState::new),
  SWALLOWED(SwallowedState::new);

  private final IntFunction<StatusState> constructor;

  StatusType(IntFunction<StatusState> constructor) {
    this.constructor = constructor;
  }

  /**
   * Returns a new status of this kind.
   *
   * @param durationTicks how long it lasts
   */
  public StatusState create(int durationTicks) {
    return constructor.apply(durationTicks);
  }
}
