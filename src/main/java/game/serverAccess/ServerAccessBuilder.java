package game.serveraccess;

import java.net.URI;
import java.util.concurrent.CompletableFuture;

/** Connects to the multiplayer server. */
public class ServerAccessBuilder {
  private ServerUseCaseInteractor interactor;
  private ServerAccessObject object;

  /**
   * Connects to the server over a WebSocket.
   *
   * @param publicIp the server's address
   * @param port the server's port
   * @return the connection
   */
  public ServerInputBoundary build(String publicIp, String port) {
    URI uri = URI.create("ws://" + publicIp + ":" + port);

    ServerAccessObject newObject = new ServerAccessObject();
    ServerUseCaseInteractor newInteractor = new ServerUseCaseInteractor();

    newObject.initializeReceiverBoundary(newInteractor);
    newInteractor.initializeSenderBoundary(newObject);

    newObject.connectWebsocket(uri);

    interactor = newInteractor;
    object = newObject;

    return interactor;
  }

  public ServerUseCaseInteractor getInteractor() {
    return interactor;
  }
}
