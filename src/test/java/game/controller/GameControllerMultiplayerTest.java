package game.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import common.InitializeGameData;
import common.InputBuffer;
import game.TestStorage;
import game.data.TextureFactory;
import game.interactor.World;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.inputdata.PlayerCommand;
import game.interactor.inputdata.WorldState;
import game.interactor.outputdata.RenderableData.Layer;
import game.serveraccess.MultiplayerSession;
import game.serveraccess.ServerInputBoundary;
import game.settings.GameSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class GameControllerMultiplayerTest {

  /** How much hp a sword, which a player starts with in hand, takes from another player. */
  private static final int SWORD_HIT = GameSettings.SWORD_DAMAGE - GameSettings.PLAYER_DEFENSE;

  /** A connection that keeps what is sent and lets a test play the server's part. */
  private static final class FakeWire implements ServerInputBoundary {
    final List<String> sent = new ArrayList<>();
    Consumer<String> listener;

    @Override
    public void sendMessage(game.serveraccess.ServerSenderData data) {}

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
  private final World world = new World(new TestStorage(), new TextureFactory());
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
  void hostSendsItsStateAndItsSkyEveryLoop() {
    controller.setMultiplayer(session, true);
    for (int i = 0; i < 3; i++) {
      controller.synchronize();
    }
    assertEquals(3, wire.count("state"));
    // Every loop, so a lightning strike reaches the visitors at once.
    assertEquals(3, wire.count("sky"));
  }

  @Test
  void visitorFollowsTheHostsSkyAndSeesTheOthers() {
    controller.setMultiplayer(session, false);
    wire.listener.accept("{\"type\":\"welcome\",\"playerId\":\"p2\"}");
    wire.listener.accept(
        "{\"type\":\"world\",\"players\":{\"p1\":\"100.0-250.0,moveleft\"},\"sky\":\"0.75,SNOW\"}");

    controller.synchronize();
    world.tick();

    assertEquals(0, wire.count("sky"), "visitors do not set the sky");
    assertEquals(0, wire.count("mobs"), "or the mobs");
    assertEquals("SNOW", world.getSky().split(",")[1]);
    // Drawn on the terrace under where their computer says they are.
    int lift = world.getMap().ground().heightAt(Ground.tileAt(100), Ground.tileAt(250))
        * Ground.STEP_PX;
    assertTrue(
        world.getSnapshot().layers().stream()
            .flatMap(layer -> layer.items().stream())
            .anyMatch(item -> item.x() == 100 && item.y() == 250 + lift),
        "the host is drawn where their computer says");
  }

  @Test
  void everyoneIsCalledByTheirServerIdWhileInMultiplayer() {
    assertEquals(0, shownAboveHeads(), "nothing over this player's own head");

    controller.setMultiplayer(session, false);
    wire.listener.accept("{\"type\":\"welcome\",\"playerId\":\"p2\"}");
    wire.listener.accept(
        "{\"type\":\"world\",\"players\":{\"p1\":\"60.0-0.0,rest,20\"},\"sky\":null}");
    controller.synchronize();
    assertEquals(3, shownAboveHeads(), "the other player's hp, experience and ID");

    controller.setMultiplayer(null, false);
    controller.synchronize();
    assertEquals(0, shownAboveHeads());
  }

  /**
   * Returns how much is shown above heads: the frontmost layer placed in the world, as the
   * hotbar, the minimap and the rest of what is fixed to the screen are over it.
   */
  private int shownAboveHeads() {
    List<Layer> layers = world.getSnapshot().layers();
    for (int i = layers.size() - 1; i >= 0; i--) {
      if (!layers.get(i).screenFixed()) {
        return layers.get(i).items().size();
      }
    }
    return 0;
  }

  @Test
  void whoeverKillsSomeoneIsToldByTheirComputer() {
    controller.setMultiplayer(session, false);
    wire.listener.accept("{\"type\":\"welcome\",\"playerId\":\"p2\"}");
    wire.listener.accept(
        "{\"type\":\"world\",\"players\":{\"p1\":\"900.0-0.0,rest,20,PLAYER,level-3-7\"},"
            + "\"sky\":null,\"commands\":[\"kill,p2,5\",\"kill,p1,5\",\"hit,p2,p1,99,0,0,"
            + "false\"]}");
    controller.synchronize();
    assertEquals("5", progress("me"));
    assertEquals("37", progress("p1"), "as their own computer says");
    world.tick();
    controller.synchronize();
    controller.synchronize();
    assertTrue(wire.sent.contains(
        "{\"type\":\"command\",\"command\":\"kill,p1," + GameSettings.PLAYER_HP + "\"}"));
  }

  /** Returns someone's level, if any, and experience. */
  private String progress(String id) {
    WorldState.EntityState state =
        WorldState.parse((String) world.getWorldState().getState().get(id));
    return (state.level() == 0 ? "" : state.level()) + "" + state.exp();
  }

  private int myHp() {
    return WorldState.parse((String) world.getLocalState().getState().get("me")).hp();
  }

  @Test
  void withoutMultiplayerHitOnPlayerIsCarriedOutHere() {
    Player other = world.addPlayer("other");
    other.setLocation(60, 0);
    world.handlePlayerCommand(PlayerCommand.getCommand("+d"));
    world.handlePlayerCommand(PlayerCommand.getCommand("+j"));
    for (int i = 0; i < 5; i++) {
      world.tick();
      controller.synchronize();
    }
    assertEquals(GameSettings.PLAYER_HP - SWORD_HIT, other.getStats().getHp());
    assertEquals(GameSettings.PLAYER_HP, myHp());
  }

  @Test
  void hittingAnotherPlayerTellsTheServerAndChangesNothingHere() {
    controller.setMultiplayer(session, false);
    wire.listener.accept("{\"type\":\"welcome\",\"playerId\":\"p2\"}");
    wire.listener.accept(
        "{\"type\":\"world\",\"players\":{\"p1\":\"60.0-0.0,rest,20\"},\"sky\":null}");
    controller.synchronize();
    world.handlePlayerCommand(PlayerCommand.getCommand("+d"));
    world.handlePlayerCommand(PlayerCommand.getCommand("+j"));
    for (int i = 0; i < 5; i++) {
      world.tick();
      controller.synchronize();
    }
    assertEquals(1, wire.sent.stream().filter(sent -> sent.contains("\"hit,")).count(),
        "one hit, told once");
    assertTrue(wire.sent.contains("{\"type\":\"command\",\"command\":\"hit,p1,p2,"
        + GameSettings.SWORD_DAMAGE + "," + GameSettings.SWORD_KNOCKBACK + ",0.0,false\"}"),
        String.valueOf(wire.sent));
    assertEquals(
        20, WorldState.parse((String) world.getWorldState().getState().get("p1")).hp());
  }

  @Test
  void hitTheServerTellsAboutHurtsThisPlayerOnce() {
    controller.setMultiplayer(session, false);
    wire.listener.accept("{\"type\":\"welcome\",\"playerId\":\"p2\"}");
    wire.listener.accept(
        "{\"type\":\"world\",\"players\":{},\"sky\":null,"
            + "\"commands\":[\"hit,p2,p1,1,48.0,0.0,false\",\"hit,p1,p2,1,0.0,0.0,false\","
            + "\"nonsense\"]}");
    controller.synchronize();
    controller.synchronize();
    assertEquals(GameSettings.PLAYER_HP - 1, myHp());
    world.tick();
    world.tick();
    assertTrue(
        WorldState.parse((String) world.getLocalState().getState().get("me")).x() > 0,
        "knocked back");
  }

  /** Returns whether time passes in the world, whose game is running. */
  private boolean timePasses() throws InterruptedException {
    Thread.sleep(100);
    String before = world.getSky();
    Thread.sleep(200);
    return !before.equals(world.getSky());
  }

  @Test
  void pausedWorldGoesOnOnlyWhileItIsShared() throws InterruptedException {
    controller.setPaused(true);
    controller.start();
    try {
      assertFalse(timePasses());
      wire.listener.accept("{\"type\":\"welcome\",\"playerId\":\"p1\"}");
      wire.listener.accept(
          "{\"type\":\"world\",\"players\":{\"p2\":\"900.0-0.0,rest,20\"},\"sky\":null}");
      controller.setMultiplayer(session, true);
      assertTrue(timePasses());
      assertTrue(world.getWorldState().getState().containsKey("p2"));
      controller.setMultiplayer(null, false);
      assertFalse(timePasses());
      assertFalse(world.getWorldState().getState().containsKey("p2"), "gone at once");
    } finally {
      controller.requestExit();
    }
  }

  @Test
  void timeOfDayAskedForWhileTheWorldStandsStillIsSetAtOnceAndStays()
      throws InterruptedException {
    controller.setPaused(true);
    controller.start();
    try {
      world.getFilter().requestTimeOfDay(0.9);
      Thread.sleep(200);
      assertFalse(world.getFilter().hasRequests(), "carried out while paused");
      assertEquals(0.9, world.getFilter().clock().timeOfDay(), 1e-3);
      assertFalse(timePasses(), "and the world still stands still");
    } finally {
      controller.requestExit();
    }
  }

  @Test
  void hitBeforePauseIsCarriedOutOnceAfterIt() throws InterruptedException {
    Player other = world.addPlayer("other");
    other.setLocation(60, 0);
    world.handlePlayerCommand(PlayerCommand.getCommand("+d"));
    world.handlePlayerCommand(PlayerCommand.getCommand("+j"));
    world.tick();
    controller.setPaused(true);
    controller.start();
    try {
      assertFalse(timePasses());
      assertEquals(GameSettings.PLAYER_HP, other.getStats().getHp());
      controller.setPaused(false);
      assertTrue(timePasses());
      assertEquals(GameSettings.PLAYER_HP - SWORD_HIT, other.getStats().getHp());
    } finally {
      controller.requestExit();
    }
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
