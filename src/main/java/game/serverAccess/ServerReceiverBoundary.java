package game.serveraccess;

/** Hears what comes from the server. */
public interface ServerReceiverBoundary {
  /**
   * Takes a message from the server.
   *
   * @param data the message
   */
  void updateLocal(ServerReceiverData data);

  /** The connection to the server has closed. */
  default void disconnected() {}
}
