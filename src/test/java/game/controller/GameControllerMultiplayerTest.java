package game.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import common.InputBuffer;
import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.World;
import game.serverAccess.MultiplayerSession;
import game.serverAccess.ServerInputBoundary;
import game.serverAccess.ServerSenderData;
import game.settings.GameSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.Test;

class GameControllerMultiplayerTest {

  /** A connection that keeps what is sent and lets a test play the server's part. */
  private static final class FakeWire implements ServerInputBoundary {
    final List<String> sent = new ArrayList<>();
    Consumer<String> listener;

    @Override
    public void sendMessage(ServerSenderData data) {}

    @Override
    public void sendText(String text) {
      sent.add(text);
    }

    @Override
    public void setMessageListener(Consumer<String> listener, Runnable onClosed) {
      this.listener = listener;
    }

    @Override
    public void closeConnection(int statusCode, String reason) {}

    long count(String type) {
      return sent.stream().filter(text -> text.contains("\"type\":\"" + type + "\"")).count();
    }
  }

  private final FakeWire wire = new FakeWire();
  private final MultiplayerSession session = new MultiplayerSession(wire);
  private final World world = new World(new GameStorage(), new TextureFactory());
  private final GameController controller =
      new GameController(world, snapshot -> {}, new InputBuffer());

  {
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
  }

  @Test
  void withoutMultiplayerNothingIsSent() {
    controller.synchronize();
    assertTrue(wire.sent.isEmpty());
  }

  @Test
  void aHostSendsItsStateAndItsSkyEveryLoop() {
    controller.setMultiplayer(session, true);
    for (int i = 0; i < 3; i++) {
      controller.synchronize();
    }
    assertEquals(3, wire.count("state"));
    // Every loop, so a lightning strike reaches the visitors at once.
    assertEquals(3, wire.count("sky"));
  }

  @Test
  void aVisitorFollowsTheHostsSkyAndSeesTheOthers() {
    controller.setMultiplayer(session, false);
    wire.listener.accept("{\"type\":\"welcome\",\"playerId\":\"p2\"}");
    wire.listener.accept(
        "{\"type\":\"world\",\"players\":{\"p1\":\"100.0-250.0,moveleft\"},\"sky\":\"0.75,SNOW\"}");

    controller.synchronize();
    world.tick();

    assertEquals(0, wire.count("sky"), "visitors do not set the sky");
    assertEquals("SNOW", world.getSky().split(",")[1]);
    assertTrue(
        world.getSnapshot().layers().stream()
            .flatMap(layer -> layer.items().stream())
            .anyMatch(item -> item.x() == 100 && item.y() == 250),
        "the host is drawn where their computer says");
  }

  @Test
  void stoppingMultiplayerStopsSending() {
    controller.setMultiplayer(session, true);
    controller.synchronize();
    int sent = wire.sent.size();
    controller.setMultiplayer(null, false);
    controller.synchronize();
    assertEquals(sent, wire.sent.size());
  }
}
