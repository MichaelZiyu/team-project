package menu.usecase.browsesaves;

import java.util.List;
import menu.usecase.save.SaveSummary;

/**
 * Application data returned by the Browse Saves interactor.
 * A successful read carries a list of {@code SaveSummary} values, which may
 * be empty. A catalog read failure produces the unavailable outcome.
 */

public sealed interface BrowseSavesOutputData {
  /**
   * The saves were listed.
   *
   * @param saves the saves
   */
  record Success(List<SaveSummary> saves) implements BrowseSavesOutputData {
    public Success {
      saves = List.copyOf(saves);
    }
  }

  /** The saves could not be read. */
  record CatalogUnavailable() implements BrowseSavesOutputData {}
}
