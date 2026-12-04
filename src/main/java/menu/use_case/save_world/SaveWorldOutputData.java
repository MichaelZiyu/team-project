package menu.use_case.save_world;

import java.util.List;
import menu.use_case.save.SaveSummary;

/** What happened when a world was saved. */
public sealed interface SaveWorldOutputData {

  /**
   * The world was saved.
   *
   * @param saves the saves there are now; empty if they could not be read
   */
  record Saved(List<SaveSummary> saves) implements SaveWorldOutputData {
    /** Keeps its own copy of the list. */
    public Saved {
      saves = List.copyOf(saves);
    }
  }

  /** The world could not be saved. */
  record Failed() implements SaveWorldOutputData {}
}
