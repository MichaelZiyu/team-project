package game.serverAccess;

public interface ServerSenderBoundary {
    void sendMessage(ServerSenderData data);
    void closeConnection(int statusCode, String reason);

    /** Sends a text message to the server as it is. */
    void sendText(String text);
}
