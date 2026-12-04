package menu.use_case.create_world;

import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The rules for naming a new world. A world's name is its save file's name, so it may hold only
 * characters a file name can, and two worlds may not share one.
 */
public final class WorldNames {

  /** The name a world gets when none is typed. */
  public static final String DEFAULT = "Untitled World";

  /** Characters no save file name may hold, on any of the systems the game runs on. */
  private static final String ILLEGAL = "/\\:*?\"<>|";

  private WorldNames() {}

  /**
   * Makes a typed name fit to be a file name: removes the characters a file name cannot hold
   * and the spaces around it.
   *
   * @param typed the name as typed; may be null
   * @return the cleaned name, or {@link #DEFAULT} if nothing is left
   */
  public static String clean(String typed) {
    if (typed == null) {
      return DEFAULT;
    }
    StringBuilder kept = new StringBuilder();
    for (char each : typed.toCharArray()) {
      if (!Character.isISOControl(each) && ILLEGAL.indexOf(each) < 0) {
        kept.append(each);
      }
    }
    String name = kept.toString().trim();
    return name.isEmpty() ? DEFAULT : name;
  }

  /**
   * Returns the first of {@code name}, {@code name (2)}, {@code name (3)}, … that no save uses.
   * Names are compared ignoring case, as macOS compares file names.
   *
   * @param name the wanted name
   * @param taken the names saves already use
   * @return a name no save uses
   */
  public static String firstFree(String name, Collection<String> taken) {
    Set<String> used =
        taken.stream().map(each -> each.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
    String candidate = name;
    for (int number = 2; used.contains(candidate.toLowerCase(Locale.ROOT)); number++) {
      candidate = name + " (" + number + ")";
    }
    return candidate;
  }
}
