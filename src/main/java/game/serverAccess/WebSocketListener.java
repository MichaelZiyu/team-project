package game.serveraccess;

import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

/** Passes what comes over the WebSocket to the server access object, a whole message at a time. */
public class WebSocketListener implements WebSocket.Listener {
  private final ServerAccessObject serverAccessObject;
  private final StringBuilder message;

  WebSocketListener(ServerAccessObject serverAccessObject) {
    this.serverAccessObject = serverAccessObject;
    this.message = new StringBuilder();
  }

  @Override
  public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
    message.append(data);
    if (last) {
      String finishedMessage = message.toString();
      serverAccessObject.handleMessage(finishedMessage);
      message.setLength(0);
    }
    return WebSocket.Listener.super.onText(webSocket, data, last);
  }

  @Override
  public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
    serverAccessObject.handleClosed();
    return WebSocket.Listener.super.onClose(webSocket, statusCode, reason);
  }

  @Override
  public void onError(WebSocket webSocket, Throwable error) {
    serverAccessObject.handleClosed();
    WebSocket.Listener.super.onError(webSocket, error);
    error.printStackTrace();
  }
}
