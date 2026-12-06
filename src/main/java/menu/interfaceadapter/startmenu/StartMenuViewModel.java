package menu.interfaceadapter.startmenu;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** What the title screen shows: a message. */
public final class StartMenuViewModel {
  private final List<Consumer<String>> messageListeners = new ArrayList<>();
  private String message = "";

  /**
   * Tells a listener the message shown now, and each time it changes.
   *
   * @param listener the listener
   */
  public void addMessageListener(Consumer<String> listener) {
    messageListeners.add(listener);
    listener.accept(message);
  }

  /**
   * Sets the message shown.
   *
   * @param message the message
   */
  public void setMessage(String message) {
    this.message = message;
    for (Consumer<String> listener : messageListeners) {
      listener.accept(message);
    }
  }
}
