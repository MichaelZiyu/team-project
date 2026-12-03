package menu.interface_adapter.save_list;

import java.util.List;
import menu.use_case.save.SaveSummary;

/** Turns saves into the Load World list's options. */
public final class SaveOptions {

  private SaveOptions() {}

  /**
   * Returns an option per save, keyed by its ID and shown by its name.
   *
   * @param saves the saves
   * @return the options, in the same order
   */
  public static List<SaveListViewModel.Option> of(List<SaveSummary> saves) {
    return saves.stream()
        .map(save -> new SaveListViewModel.Option(save.id().value(), save.displayName()))
        .toList();
  }
}
