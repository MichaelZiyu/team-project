package game.serveraccess;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EarlyMessagesTest {

  @Test
  void messagesThatArriveBeforeAnyoneListensAreHandedOverOnceSomeoneDoes() {
    ServerUseCaseInteractor connection = new ServerUseCaseInteractor();
    // The server welcomes a connection the moment it opens, before the game is listening.
    connection.updateLocal(new ServerReceiverData("{\"type\":\"welcome\",\"playerId\":\"p1\"}"));
    connection.updateLocal(new ServerReceiverData("{\"type\":\"worlds\",\"worlds\":[]}"));

    List<String> heard = new ArrayList<>();
    connection.setMessageListener(heard::add, () -> {});
    connection.updateLocal(new ServerReceiverData("later"));

    assertEquals(
        List.of("{\"type\":\"welcome\",\"playerId\":\"p1\"}", "{\"type\":\"worlds\",\"worlds\":[]}",
        "later"),
        heard);
  }

  @Test
  void sessionKnowsItsOwnIdEvenWhenTheWelcomeCameFirst() {
    ServerUseCaseInteractor connection = new ServerUseCaseInteractor();
    connection.updateLocal(new ServerReceiverData("{\"type\":\"welcome\",\"playerId\":\"p1\"}"));

    MultiplayerSession session = new MultiplayerSession(connection);
    connection.updateLocal(new ServerReceiverData(
        "{\"type\":\"world\",\"players\":{\"p1\":\"0.0-0.0,rest\",\"p2\":\"5.0-5.0,rest\"},"
        + "\"sky\":null}"));

    assertEquals("p1", session.playerId());
    assertEquals(java.util.Map.of("p2", "5.0-5.0,rest"), session.latestEntities(),
        "no ghost of oneself");
  }
}
