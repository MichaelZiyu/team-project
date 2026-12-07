package game.interactor.gamemodel.entitystates;

import java.util.function.Supplier;

/**
 * Being held fast, such as in a mouth: the entity cannot walk, jump, attack, use items or skills,
 * raise a shield or parry, and stays where it is held, wherever its holder goes.
 */
public final class HeldState extends SystemStatus {
  private static final long serialVersionUID = 1L;

  /** Where the entity is held; lost with a saved game, when it is held nowhere. */
  private final transient Supplier<double[]> anchor;

  /**
   * Creates the state.
   *
   * @param durationTicks how long it lasts, in ticks
   * @param anchor where the entity is held, asked each tick: the middle of its feet
   */
  public HeldState(int durationTicks, Supplier<double[]> anchor) {
    super(durationTicks);
    this.anchor = anchor;
  }

  @Override
  public boolean preventsMoving() {
    return true;
  }

  @Override
  public boolean preventsActing() {
    return true;
  }

  @Override
  public boolean preventsShielding() {
    return true;
  }

  @Override
  public double[] getAnchor() {
    return anchor == null ? null : anchor.get();
  }
}
