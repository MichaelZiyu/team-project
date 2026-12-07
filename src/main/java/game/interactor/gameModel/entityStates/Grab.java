package game.interactor.gamemodel.entitystates;

import game.settings.GameSettings;
import java.util.List;
import java.util.function.Supplier;

/**
 * A way of holding someone fast: nothing but the game's own statuses together, which whoever is
 * grabbed is put under; how long they have to break free, by pressing the shield key so many
 * times, which takes them all off at once; and the status they are put under, told to everyone,
 * if they do not in time.
 */
public enum Grab {

  /**
   * A sandworm's bite: held in its mouth, gnawed, never to death, and swallowed whole unless
   * freed in time; they die once it is swallowed, not before.
   */
  SANDWORM_BITE(GameSettings.SANDWORM_GRAB_ESCAPE_PRESSES, GameSettings.SANDWORM_MOUTH_REACH,
      GameSettings.SANDWORM_GRAB_TICKS, StatusType.SWALLOWED, GameSettings.SWALLOWED_TICKS) {
    @Override
    public List<SystemStatus> statuses(Supplier<double[]> anchor) {
      int escape = GameSettings.SANDWORM_GRAB_TICKS;
      int swallowed = escape + GameSettings.SANDWORM_SWALLOW_TICKS;
      return List.of(
          new HeldState(swallowed, anchor),
          new PulseDamageState(escape, GameSettings.SANDWORM_GRAB_DAMAGE,
              GameSettings.SANDWORM_GRAB_DAMAGE_EVERY_TICKS),
          new DevourState(swallowed));
    }
  };

  private final int escapePresses;
  private final int reach;
  private final int escapeTicks;
  private final StatusType unescaped;
  private final int unescapedTicks;

  Grab(int escapePresses, int reach, int escapeTicks, StatusType unescaped,
      int unescapedTicks) {
    this.escapePresses = escapePresses;
    this.reach = reach;
    this.escapeTicks = escapeTicks;
    this.unescaped = unescaped;
    this.unescapedTicks = unescapedTicks;
  }

  /**
   * Returns the statuses whoever is grabbed is put under, new ones each time.
   *
   * @param anchor where they are held, asked each tick: the middle of their feet
   */
  public abstract List<SystemStatus> statuses(Supplier<double[]> anchor);

  /** Returns how many presses of the shield key break free of it. */
  public int getEscapePresses() {
    return escapePresses;
  }

  /** Returns how long whoever is grabbed may break free, in ticks; after that, they cannot. */
  public int getEscapeTicks() {
    return escapeTicks;
  }

  /** Returns the status whoever did not break free in time is put under, as everyone sees. */
  public StatusType getUnescaped() {
    return unescaped;
  }

  /** Returns how long that status lasts at most, in ticks. */
  public int getUnescapedTicks() {
    return unescapedTicks;
  }

  /** Returns how far in front of its holder's feet whoever is grabbed is held, in pixels. */
  public int getReach() {
    return reach;
  }
}
