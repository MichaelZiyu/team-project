package menu.interfaceadapter.savelist;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** What the save list shows: the saves, and a message. */
public final class SaveListViewModel {
  private final List<Consumer<List<Option>>> optionListeners = new ArrayList<>();
  private final List<Consumer<String>> messageListeners = new ArrayList<>();
  private List<Option> options = List.of();
  private String message = "";

  /**
   * Tells a listener the saves shown now, and each time they change.
   *
   * @param listener the listener
   */
  public void addOptionsListener(Consumer<List<Option>> listener) {
    optionListeners.add(listener);
    listener.accept(options);
  }

  /**
   * Sets the saves shown.
   *
   * @param options the saves
   */
  public void setOptions(List<Option> options) {
    this.options = List.copyOf(options);
    for (Consumer<List<Option>> listener : optionListeners) {
      listener.accept(this.options);
    }
  }

  /** Returns the saves listed now. */
  public List<Option> options() {
    return options;
  }

  /**
   * Listens to the Load World screen's status line, starting with what it says now.
   *
   * @param listener told each new message; empty means nothing to say
   */
  public void addMessageListener(Consumer<String> listener) {
    messageListeners.add(listener);
    listener.accept(message);
  }

  /**
   * Sets the Load World screen's status line.
   *
   * @param message what to say; empty for nothing
   */
  public void setMessage(String message) {
    this.message = message;
    for (Consumer<String> listener : messageListeners) {
      listener.accept(message);
    }
  }

  /** Returns what the status line says now. */
  public String message() {
    return message;
  }

  /**
   * A save in the list.
   *
   * @param selectionKey what it is chosen by
   * @param displayName what it is shown as
   */
  public record Option(String selectionKey, String displayName) {
    @Override
    public String toString() {
      return displayName;
    }
  }
}
