package menu.use_case.create_world;

import java.util.function.LongSupplier;

/** The rule for reading a typed seed. */
public final class Seeds {

  private Seeds() {}

  /**
   * Reads a typed seed: nothing typed means a random seed, a whole number is used as it is, and
   * any other text is turned into a number, so word seeds work too.
   *
   * @param typed the seed as typed; may be null
   * @param random gives a random seed when none is typed
   * @return the seed
   */
  public static long parse(String typed, LongSupplier random) {
    String seed = typed == null ? "" : typed.trim();
    if (seed.isEmpty()) {
      return random.getAsLong();
    }
    try {
      return Long.parseLong(seed);
    } catch (NumberFormatException notANumber) {
      return seed.hashCode();
    }
  }
}
