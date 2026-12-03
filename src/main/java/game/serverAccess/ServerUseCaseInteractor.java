package game.serverAccess;

import java.util.function.Consumer;

class ServerUseCaseInteractor implements ServerReceiverBoundary, ServerInputBoundary {
    private volatile Consumer<String> onMessage = text -> {};
    private volatile Runnable onClosed = () -> {};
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
        onMessage.accept(data.getData());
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
    public void setMessageListener(Consumer<String> onMessage, Runnable onClosed) {
        this.onMessage = onMessage;
        this.onClosed = onClosed;
    }

    @Override
    public void disconnected() {
        onClosed.run();
    }
}
