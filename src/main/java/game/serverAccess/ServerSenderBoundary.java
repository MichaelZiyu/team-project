package game.serveraccess;

/** Sends to the server. */
public interface ServerSenderBoundary {
  /**
   * Sends a world's state to the server.
   *
   * @param data the state
   */
  void sendMessage(ServerSenderData data);

  /**
   * Closes the connection.
   *
   * @param statusCode the WebSocket close code
   * @param reason why it is closed
   */
  void closeConnection(int statusCode, String reason);

  /** Sends a text message to the server as it is. */
  void sendText(String text);
}
