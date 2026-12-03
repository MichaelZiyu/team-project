package game.serverAccess;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

class ServerUseCaseInteractor implements ServerReceiverBoundary, ServerInputBoundary {
    /** Who hears each message; null until someone listens. */
    private Consumer<String> onMessage;
    private Runnable onClosed = () -> {};

    /**
     * Messages that came before anyone listened, such as the server's
     * welcome, sent the moment the connection opens; handed over in order
     * once someone does.
     */
    private final List<String> early = new ArrayList<>();
    private boolean closedEarly;
    private ServerReceiverData savedMessage;
    private ServerSenderBoundary senderBoundary;

    public ServerUseCaseInteractor()
    {
        savedMessage = new ServerReceiverData("");
    }
    public void initializeSenderBoundary(ServerSenderBoundary serverAccessObject)
    //note that it isn't immediately initialized
    {
        senderBoundary = serverAccessObject;
    }
    @Override
    public void updateLocal(ServerReceiverData data) {
        Consumer<String> listener;
        synchronized (this) {
            listener = onMessage;
            if (listener == null) {
                early.add(data.getData());
            }
        }
        if (listener != null) {
            listener.accept(data.getData());
        }
        savedMessage = data;
        //this message can be turned into a WorldState object through
    }
    public void sendMessage(ServerSenderData data)
    {
        senderBoundary.sendMessage(data);
    }

    @Override
    public void closeConnection(int statusCode, String reason) {
        senderBoundary.closeConnection(statusCode, reason);
    }

    @Override
    public void sendText(String text) {
        senderBoundary.sendText(text);
    }

    @Override
    public synchronized void setMessageListener(Consumer<String> onMessage, Runnable onClosed) {
        // Held, so no new message can slip in between the early ones.
        for (String message : early) {
            onMessage.accept(message);
        }
        early.clear();
        this.onMessage = onMessage;
        this.onClosed = onClosed;
        if (closedEarly) {
            onClosed.run();
        }
    }

    @Override
    public void disconnected() {
        Runnable closed;
        synchronized (this) {
            if (onMessage == null) {
                closedEarly = true;
                return;
            }
            closed = onClosed;
        }
        closed.run();
    }
}
