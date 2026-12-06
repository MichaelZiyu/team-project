package game.serveraccess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class MultiplayerSessionTest {

  private static final ObjectMapper JSON = new ObjectMapper();

  /** A connection that keeps what is sent and lets a test play the server's part. */
  private static final class FakeWire implements ServerInputBoundary {
    final List<String> sent = new ArrayList<>();
    Consumer<String> listener;
    Runnable onClosed;
    boolean closed;

    @Override
    public void sendMessage(ServerSenderData data) {}

    @Override
    public void sendText(String text) {
      sent.add(text);
    }

    @Override
    public void setMessageListener(Consumer<String> listener, Runnable onClosed) {
      this.listener = listener;
      this.onClosed = onClosed;
    }

    @Override
    public void closeConnection(int statusCode, String reason) {
      closed = true;
    }

    void serverSays(String json) {
      listener.accept(json);
    }

    JsonNode lastSent() throws Exception {
      return JSON.readTree(sent.getLast());
    }
  }

  private final FakeWire wire = new FakeWire();
  private final List<String> heard = new ArrayList<>();
  private final MultiplayerSession session = new MultiplayerSession(wire);

  {
    session.setListener(
        new MultiplayerSession.Listener() {
          @Override
          public void hosted(String worldId) {
            heard.add("hosted " + worldId);
          }

          @Override
          public void worlds(List<MultiplayerSession.WorldInfo> worlds) {
            heard.add("worlds " + worlds);
          }

          @Override
          public void joined(MultiplayerSession.JoinedWorld world) {
            heard.add("joined " + world);
          }

          @Override
          public void closed() {
            heard.add("closed");
          }

          @Override
          public void disconnected() {
            heard.add("disconnected");
          }
        });
  }

  @Test
  void theServerGivesThePlayerTheirId() {
    assertNull(session.playerId());
    wire.serverSays("{\"type\":\"welcome\",\"playerId\":\"p7\"}");
    assertEquals("p7", session.playerId());
  }

  @Test
  void hostingSendsTheWorldsNameSeedAndSky() throws Exception {
    session.host("fakeworld", 42L, "0.5,CLEAR");
    JsonNode sent = wire.lastSent();
    assertEquals("host", sent.get("type").asText());
    assertEquals("fakeworld", sent.get("name").asText());
    assertEquals(42L, sent.get("seed").asLong());
    assertEquals("0.5,CLEAR", sent.get("sky").asText());
    wire.serverSays("{\"type\":\"hosted\",\"worldId\":\"w1\"}");
    assertEquals(List.of("hosted w1"), heard);
  }

  @Test
  void theListOfWorldsIsReadOut() throws Exception {
    session.list();
    assertEquals("list", wire.lastSent().get("type").asText());
    wire.serverSays(
        "{\"type\":\"worlds\",\"worlds\":[{\"id\":\"w1\",\"name\":\"fakeworld\",\"players\":2}]}");
    assertEquals(
        List.of("worlds " + List.of(new MultiplayerSession.WorldInfo("w1", "fakeworld", 2))),
        heard);
  }

  @Test
  void joiningGivesTheWorldsSeedAndSky() throws Exception {
    session.join("w1");
    JsonNode sent = wire.lastSent();
    assertEquals("join", sent.get("type").asText());
    assertEquals("w1", sent.get("worldId").asText());
    wire.serverSays(
        "{\"type\":\"joined\",\"worldId\":\"w1\",\"name\":\"fakeworld\",\"seed\":42,"
        + "\"sky\":\"0.25,RAIN\"}");
    assertEquals(
        List.of("joined " + new MultiplayerSession.JoinedWorld("w1", "fakeworld", 42L,
        "0.25,RAIN")),
        heard);
  }

  @Test
  void longSeedReachesVisitorsExactly() throws Exception {
    for (long seed : new long[] {-4962768465676381896L, Long.MAX_VALUE, Long.MIN_VALUE}) {
      heard.clear();
      session.host("fakeworld", seed, null);
      JsonNode sent = wire.lastSent().get("seed");
      assertTrue(sent.isTextual(), "the JavaScript server would round it as a number");
      wire.serverSays(
          "{\"type\":\"joined\",\"worldId\":\"w1\",\"name\":\"fakeworld\",\"seed\":" + sent + "}");
      assertEquals(
          List.of("joined " + new MultiplayerSession.JoinedWorld("w1", "fakeworld", seed, null)),
          heard);
    }
  }

  @Test
  void theNewestWorldIsKeptWithoutThePlayersOwnEntry() {
    wire.serverSays("{\"type\":\"welcome\",\"playerId\":\"p1\"}");
    assertTrue(session.latestEntities().isEmpty());
    wire.serverSays(
        "{\"type\":\"world\",\"players\":{\"p1\":\"1.0-2.0,rest\",\"p2\":\"3.0-4.0,moveleft\"},"
        + "\"mobs\":{\"z\":\"5.0-6.0,rest\"},\"sky\":\"0.5,CLEAR\"}");
    assertEquals(Map.of("p2", "3.0-4.0,moveleft", "z", "5.0-6.0,rest"), session.latestEntities());
    assertEquals("0.5,CLEAR", session.latestSky());
  }

  @Test
  void everyCommandIsTakenOnceAndNoneFromTheWorldBefore() {
    wire.serverSays("{\"type\":\"world\",\"players\":{},\"commands\":[\"a\"]}");
    wire.serverSays("{\"type\":\"world\",\"players\":{},\"commands\":[\"b\",\"c\"]}");
    assertEquals(List.of("a", "b", "c"), session.takeCommands());
    assertEquals(List.of(), session.takeCommands());

    wire.serverSays("{\"type\":\"world\",\"players\":{},\"commands\":[\"d\"]}");
    wire.serverSays("{\"type\":\"joined\",\"worldId\":\"w2\"}");
    assertEquals(List.of(), session.takeCommands());
  }

  @Test
  void playerWithNoStateYetIsLeftOut() {
    wire.serverSays("{\"type\":\"welcome\",\"playerId\":\"p1\"}");
    wire.serverSays("{\"type\":\"world\",\"players\":{\"p2\":null},\"sky\":null}");
    assertTrue(session.latestEntities().isEmpty());
  }

  @Test
  void statesSkiesAndLeavingAreSent() throws Exception {
    session.sendState("1.0-2.0,rest");
    assertEquals("1.0-2.0,rest", wire.lastSent().get("state").asText());
    session.sendSky("0.5,SNOW");
    assertEquals("sky", wire.lastSent().get("type").asText());
    assertEquals("0.5,SNOW", wire.lastSent().get("sky").asText());
    session.sendMobs(Map.of("z", "5.0-6.0,rest"));
    assertEquals("mobs", wire.lastSent().get("type").asText());
    assertEquals("5.0-6.0,rest", wire.lastSent().get("mobs").get("z").asText());
    session.leave();
    assertEquals("leave", wire.lastSent().get("type").asText());
  }

  @Test
  void theWorldClosingAndTheConnectionDroppingAreHeard() {
    wire.serverSays("{\"type\":\"closed\",\"worldId\":\"w1\"}");
    wire.onClosed.run();
    assertEquals(List.of("closed", "disconnected"), heard);
  }

  @Test
  void anythingElseIsIgnored() {
    wire.serverSays("connection established");
    wire.serverSays("{\"type\":\"error\",\"reason\":\"nope\"}");
    wire.serverSays("{\"type\":\"surprise\"}");
    assertTrue(heard.isEmpty());
  }
}
