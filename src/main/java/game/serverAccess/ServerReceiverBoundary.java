package game.serverAccess;

public interface ServerReceiverBoundary {
    void updateLocal(ServerReceiverData data);

    /** The connection to the server has closed. */
    default void disconnected() {}
}
