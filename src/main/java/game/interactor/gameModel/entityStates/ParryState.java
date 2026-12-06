package game.interactor.gamemodel.entitystates;

import game.settings.GameSettings;

/** Having just raised a shield: every attack is turned back on whoever makes it. */
public final class ParryState extends PositiveStatus {
  private static final long serialVersionUID = 1L;

  /** Creates a parry for {@link GameSettings#PARRY_TICKS} ticks. */
  public ParryState() {
    this(GameSettings.PARRY_TICKS);
  }

  /**
   * Creates a parry.
   *
   * @param durationTicks how long it lasts, in ticks
   */
  public ParryState(int durationTicks) {
    super(durationTicks);
  }

  @Override
  public boolean parries() {
    return true;
  }
}
