package menu.interface_adapter.new_world;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** What the New World screen shows: its status line, and whether a world is being made. */
public final class NewWorldViewModel {

  private final List<Consumer<String>> messageListeners = new ArrayList<>();
  private final List<Consumer<Boolean>> creatingListeners = new ArrayList<>();
  private String message = "";
  private boolean creating;

  /**
   * Listens to the status line, starting with what it says now.
   *
   * @param listener told each new message; empty means nothing to say
   */
  public void addMessageListener(Consumer<String> listener) {
    messageListeners.add(listener);
    listener.accept(message);
  }

  /**
   * Listens to whether a world is being made, starting with now.
   *
   * @param listener told true while a world is being made
   */
  public void addCreatingListener(Consumer<Boolean> listener) {
    creatingListeners.add(listener);
    listener.accept(creating);
  }

  /**
   * Sets the status line.
   *
   * @param message what to say; empty for nothing
   */
  public void setMessage(String message) {
    this.message = message;
    messageListeners.forEach(listener -> listener.accept(message));
  }

  /**
   * Sets whether a world is being made.
   *
   * @param creating true while it is
   */
  public void setCreating(boolean creating) {
    this.creating = creating;
    creatingListeners.forEach(listener -> listener.accept(creating));
  }

  /** Returns what the status line says now. */
  public String message() {
    return message;
  }

  /** Returns whether a world is being made. */
  public boolean isCreating() {
    return creating;
  }
}
