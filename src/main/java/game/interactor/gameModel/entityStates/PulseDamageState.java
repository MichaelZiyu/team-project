package game.interactor.gamemodel.entitystates;

/**
 * Losing some hp at a time, every so often, such as while gnawed: the first time once that long
 * has gone by, and then again each time it has, whatever the entity's defense. It never takes the
 * last hp.
 */
public final class PulseDamageState extends SystemStatus {
  private static final long serialVersionUID = 1L;

  private final int durationTicks;
  private final double damage;
  private final int everyTicks;

  /**
   * Creates the state.
   *
   * @param durationTicks how long it lasts, in ticks
   * @param damage how much hp the entity loses each time
   * @param everyTicks how many ticks apart it loses it
   */
  public PulseDamageState(int durationTicks, double damage, int everyTicks) {
    super(durationTicks);
    this.durationTicks = durationTicks;
    this.damage = damage;
    this.everyTicks = Math.max(1, everyTicks);
  }

  @Override
  public boolean sparesLife() {
    return true;
  }

  @Override
  public double getHpLossPerTick() {
    int gone = durationTicks - getRemainingTicks();
    return gone > 0 && gone % everyTicks == 0 ? damage : 0;
  }
}
