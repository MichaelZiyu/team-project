package game.serveraccess;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.http.WebSocket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Speaks the multiplayer server's messages over a connection: offers a world, asks for the list of
 * worlds, joins one, and sends the player's state and the world's sky; and reads what the server
 * sends back.
 *
 * <p>Messages arrive on the connection's own thread. The newest world, minus the player's own
 * entry, is kept for the game loop to take ({@link #latestEntities}, {@link #latestSky}), and so is
 * every command until it is taken ({@link #takeCommands}); everything else goes to the {@link
 * Listener}, on that same thread.
 */
public final class MultiplayerSession {

  /** One world in the list: its server ID, its name, and how many players are in it. */
  public record WorldInfo(String id, String name, int players) {}

  /** The world just joined: its ID and name, the seed to build it from, and its sky. */
  public record JoinedWorld(String worldId, String name, long seed, String sky) {}

  /** Told about the server's answers, on the connection's thread. */
  public interface Listener {

    /** The world offered is now in the list, under this ID. */
    default void hosted(String worldId) {}

    /** The worlds there are, now or since they changed. */
    default void worlds(List<WorldInfo> worlds) {}

    /** The player is now in this world. */
    default void joined(JoinedWorld world) {}

    /** The world the player was in has closed: its host left. */
    default void closed() {}

    /** The connection to the server has closed. */
    default void disconnected() {}
  }

  private static final ObjectMapper JSON = new ObjectMapper();

  private final ServerInputBoundary wire;
  private volatile Listener listener = new Listener() {};
  private volatile String playerId;
  private volatile Map<String, String> latestEntities = Map.of();
  private volatile String latestSky;

  /** Commands the game loop has not taken yet. Unlike states, none may be skipped. */
  private final Queue<String> commands = new ConcurrentLinkedQueue<>();

  /**
   * Starts speaking over a connection to the server.
   *
   * @param wire the connection
   */
  public MultiplayerSession(ServerInputBoundary wire) {
    this.wire = Objects.requireNonNull(wire);
    wire.setMessageListener(this::receive, () -> listener.disconnected());
  }

  /**
   * Sets who hears the server's answers.
   *
   * @param listener told on the connection's thread
   */
  public void setListener(Listener listener) {
    this.listener = Objects.requireNonNull(listener);
  }

  /**
   * Returns the ID the server gave this player.
   *
   * @return the ID, or null until the server has said
   */
  public String playerId() {
    return playerId;
  }

  /** Offers the player's world to others. */
  public void host(String name, long seed, String sky) {
    ObjectNode message = message("host");
    message.put("name", name);
    // As text: the server is JavaScript, whose numbers would round a seed this long, and the
    // visitors would build a different map.
    message.put("seed", Long.toString(seed));
    message.put("sky", sky);
    send(message);
  }

  /** Asks for the list of worlds, now and whenever it changes. */
  public void list() {
    send(message("list"));
  }

  /** Joins a world as a visitor. */
  public void join(String worldId) {
    ObjectNode message = message("join");
    message.put("worldId", worldId);
    send(message);
  }

  /** Sends the player's state, in the world they are in. */
  public void sendState(String state) {
    ObjectNode message = message("state");
    message.put("state", state);
    send(message);
  }

  /** Sends a command to everyone in the player's world, the player included. */
  public void sendCommand(String command) {
    ObjectNode message = message("command");
    message.put("command", command);
    send(message);
  }

  /** Sends the world's time and weather; the server takes it from the host only. */
  public void sendSky(String sky) {
    ObjectNode message = message("sky");
    message.put("sky", sky);
    send(message);
  }

  /** Sends the state of the world's mobs, by ID; the server takes it from the host only. */
  public void sendMobs(Map<String, ?> mobs) {
    ObjectNode message = message("mobs");
    message.set("mobs", JSON.valueToTree(mobs));
    send(message);
  }

  /** Leaves the world the player is in; a host leaving closes it. */
  public void leave() {
    send(message("leave"));
  }

  /** Closes the connection. */
  public void close() {
    wire.closeConnection(WebSocket.NORMAL_CLOSURE, "Left multiplayer");
  }

  /**
   * Returns the newest state of the other players, and of the host's mobs for a visitor.
   *
   * @return entity ID to state; empty until the server sends a world
   */
  public Map<String, String> latestEntities() {
    return latestEntities;
  }

  /**
   * Returns the newest time and weather of the player's world.
   *
   * @return the sky, or null if none has come
   */
  public String latestSky() {
    return latestSky;
  }

  /**
   * Takes the commands that came since the last time, oldest first.
   *
   * @return the commands, which will not be returned again
   */
  public List<String> takeCommands() {
    List<String> taken = new ArrayList<>();
    String command;
    while ((command = commands.poll()) != null) {
      taken.add(command);
    }
    return taken;
  }

  private void receive(String text) {
    JsonNode message;
    try {
      message = JSON.readTree(text);
    } catch (JsonProcessingException notJson) {
      return;
    }
    if (message == null || !message.has("type")) {
      return;
    }
    switch (message.get("type").asText()) {
      case "welcome" -> playerId = message.path("playerId").asText(null);
      case "hosted" -> listener.hosted(message.path("worldId").asText());
      case "worlds" -> listener.worlds(worlds(message.path("worlds")));
      case "joined" -> {
        // Whatever is left is from the world before.
        commands.clear();
        listener.joined(
            new JoinedWorld(
                message.path("worldId").asText(),
                message.path("name").asText(),
                message.path("seed").asLong(),
                text(message.path("sky"))));
      }
      case "world" -> readWorld(message);
      case "closed" -> listener.closed();
      default -> {
        // Errors and anything new are not the game's to act on.
      }
    }
  }

  private void readWorld(JsonNode message) {
    Map<String, String> entities = new HashMap<>();
    for (String group : List.of("players", "mobs")) {
      message
          .path(group)
          .fields()
          .forEachRemaining(
              entry -> {
                String state = text(entry.getValue());
                if (state != null && !entry.getKey().equals(playerId)) {
                  entities.put(entry.getKey(), state);
                }
              });
    }
    latestEntities = Map.copyOf(entities);
    latestSky = text(message.path("sky"));
    message.path("commands").forEach(command -> commands.add(command.asText()));
  }

  private static List<WorldInfo> worlds(JsonNode list) {
    List<WorldInfo> worlds = new ArrayList<>();
    for (JsonNode world : list) {
      worlds.add(
          new WorldInfo(
              world.path("id").asText(), world.path("name").asText(),
              world.path("players").asInt()));
    }
    return worlds;
  }

  private static String text(JsonNode node) {
    return node == null || node.isNull() || node.isMissingNode() ? null : node.asText();
  }

  private static ObjectNode message(String type) {
    ObjectNode message = JSON.createObjectNode();
    message.put("type", type);
    return message;
  }

  private void send(ObjectNode message) {
    wire.sendText(message.toString());
  }
}
