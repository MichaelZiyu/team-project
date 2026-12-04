package menu.use_case.delete_world;

import java.util.List;
import menu.use_case.save.SaveSummary;

/** What happened when a world was deleted. */
public sealed interface DeleteWorldOutputData {

  /**
   * The world was deleted.
   *
   * @param saves the saves left
   */
  record Deleted(List<SaveSummary> saves) implements DeleteWorldOutputData {
    /** Keeps its own copy of the list. */
    public Deleted {
      saves = List.copyOf(saves);
    }
  }

  /** The world could not be deleted, or the saves left could not be read. */
  record Failed() implements DeleteWorldOutputData {}
}
