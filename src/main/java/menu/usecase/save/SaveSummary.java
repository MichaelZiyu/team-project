package menu.usecase.save;

import java.util.Objects;

/**
 * Application data describing one entry in the save catalog.
 * It pairs a {@code SaveId} used for selection with a display name used
 * by the presenter.
 * The information needed to list a save before opening it.
 */

public final class SaveSummary {
  private final SaveId id;
  private final String displayName;

  /**
   * Creates a summary.
   *
   * @param id the save's id
   * @param displayName what it is shown as
   */
  public SaveSummary(SaveId id, String displayName) {
    this.id = id;
    this.displayName = displayName;
  }

  /**
   * Returns the save's id.
   *
   * @return the id
   */
  public SaveId id() {
    return id;
  }

  /**
   * Returns what the save is shown as.
   *
   * @return the name
   */
  public String displayName() {
    return displayName;
  }

  @Override
  public boolean equals(Object other) {
    if (!(other instanceof SaveSummary)) {
      return false;
    }
    SaveSummary otherSummary = (SaveSummary) other;
    return Objects.equals(id, otherSummary.id)
        && Objects.equals(displayName, otherSummary.displayName);
  }

  @Override
  public int hashCode() {
    return 31 * Objects.hashCode(id) + Objects.hashCode(displayName);
  }

  @Override
  public String toString() {
    return "SaveSummary[id=" + id + ", displayName=" + displayName + "]";
  }
}
