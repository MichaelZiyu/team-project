package game.serverAccess;

import java.util.function.Consumer;

public interface ServerInputBoundary {
    void sendMessage(ServerSenderData data);
    void closeConnection(int statusCode, String reason);

    /**
     * Sends a text message to the server as it is.
     *
     * @param text the message, such as a JSON object
     */
    void sendText(String text);

    /**
     * Sets who hears each message from the server, and when the connection closes.
     * Both are called on the connection's own thread.
     *
     * @param onMessage told each message's text
     * @param onClosed run once the connection has closed
     */
    void setMessageListener(Consumer<String> onMessage, Runnable onClosed);
}
