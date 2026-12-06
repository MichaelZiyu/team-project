package menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.TestStorage;
import game.WorldGenerator;
import game.serveraccess.ServerInputBoundary;
import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.SwingUtilities;
import menu.interfaceadapter.navigation.NavigationViewModel;
import menu.interfaceadapter.navigation.ScreenId;
import menu.interfaceadapter.savelist.SaveListViewModel;
import org.junit.jupiter.api.Test;

class MultiplayerFlowTest {

  /** One connection to a pretend server: what the game sent, and a way to answer. */
  private static final class FakeWire implements ServerInputBoundary {
    final List<String> sent = new CopyOnWriteArrayList<>();
    volatile Consumer<String> listener;
    volatile Runnable onClosed;
    volatile boolean closed;

    @Override
    public void sendMessage(game.serveraccess.ServerSenderData data) {}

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

    boolean sentType(String type) {
      return sent.stream().anyMatch(text -> text.contains("\"type\":\"" + type + "\""));
    }

    String lastOf(String type) {
      return sent.stream().filter(text -> text.contains("\"type\":\"" + type + "\""))
          .reduce((a, b) -> b).orElse("");
    }

    void say(String json) {
      listener.accept(json);
    }
  }

  private final List<FakeWire> wires = new CopyOnWriteArrayList<>();
  private final SaveListViewModel saves = new SaveListViewModel();
  private final BlockingQueue<ScreenId> screens = new LinkedBlockingQueue<>();
  private NavigationViewModel navigation;
  private PanelManager panels;

  @org.junit.jupiter.api.io.TempDir java.nio.file.Path root;
  private TestSaves testSaves;

  private void setUp() throws Exception {
    testSaves = TestSaves.withSampleWorld(root);
    SwingUtilities.invokeAndWait(() -> {
      navigation = new NavigationViewModel();
      panels = new PanelManager(null, null, saves, testSaves.storage, navigation, () -> {
        FakeWire wire = new FakeWire();
        wires.add(wire);
        return wire;
      }, testSaves.catalog, testSaves.catalog);
      navigation.addScreenListener(screens::add);
      saves.setOptions(List.of(new SaveListViewModel.Option(WorldGenerator.SAMPLE,
          WorldGenerator.SAMPLE)));
    });
  }

  private static Stream<Component> all(Container in) {
    return Stream.of(in.getComponents())
        .flatMap(c -> Stream.concat(Stream.of(c),
        c instanceof Container k ? all(k) : Stream.empty()));
  }

  private <T> T find(ScreenId screen, Class<T> type) {
    return all(panels.panelFor(screen)).filter(type::isInstance).map(type::cast).findFirst()
        .orElseThrow();
  }

  private JButton button(ScreenId screen, String text) {
    return all(panels.panelFor(screen))
        .filter(c -> c instanceof JButton b && b.getText().equals(text))
        .map(JButton.class::cast).findFirst().orElseThrow();
  }

  private boolean shows(ScreenId screen, String text) {
    return all(panels.panelFor(screen)).anyMatch(c ->
        c instanceof JLabel l && l.isVisible() && text.equals(l.getText()));
  }

  private static void await(BooleanSupplier condition, String what) throws Exception {
    for (int i = 0; i < 200 && !condition.getAsBoolean(); i++) {
      Thread.sleep(50);
    }
    assertTrue(condition.getAsBoolean(), what);
  }

  private ScreenId nextScreen(ScreenId expected) throws Exception {
    ScreenId screen;
    do {
      screen = screens.poll(20, TimeUnit.SECONDS);
    } while (screen != null && screen != expected);
    return screen;
  }

  /** Leaves the game with the in-game menu's quit button: Save and Quit, or Leave World. */
  private void quit() throws Exception {
    SwingUtilities.invokeAndWait(() -> all(panels.panelFor(ScreenId.GAME))
        .filter(c -> c instanceof JButton b
            && (b.getText().equals("Save and Quit") || b.getText().equals("Leave World")))
        .map(JButton.class::cast).findFirst().orElseThrow().doClick());
  }

  @Test
  void hostingOffersTheWorldByNameAndSeedAndSharesTheGame() throws Exception {
    setUp();
    SwingUtilities.invokeAndWait(() -> button(ScreenId.SAVES, "Load").doClick());
    assertEquals(ScreenId.GAME, nextScreen(ScreenId.GAME));

    SwingUtilities.invokeAndWait(() -> find(ScreenId.GAME, JCheckBox.class).doClick());
    await(() -> !wires.isEmpty() && wires.getFirst().sentType("host"), "the world is offered");
    FakeWire wire = wires.getFirst();
    assertTrue(wire.lastOf("host").contains("\"name\":\"" + WorldGenerator.SAMPLE + "\""),
        wire.lastOf("host"));
    assertTrue(wire.lastOf("host").contains("\"seed\":"), "with its seed");

    wire.say("{\"type\":\"welcome\",\"playerId\":\"p1\"}");
    wire.say("{\"type\":\"hosted\",\"worldId\":\"w1\"}");
    await(() -> {
      try {
        boolean[] shown = new boolean[1];
        SwingUtilities.invokeAndWait(() -> shown[0] = !shows(ScreenId.GAME, "Connecting…"));
        return shown[0];
      } catch (Exception e) {
        return false;
      }
    }, "connected once the server says it is hosted");
    await(() -> wire.sentType("state"), "the game sends its state");

    SwingUtilities.invokeAndWait(() -> find(ScreenId.GAME, JCheckBox.class).doClick());
    await(() -> wire.sentType("leave") && wire.closed, "switching off leaves and disconnects");
    quit();
    assertEquals(ScreenId.SAVES, nextScreen(ScreenId.SAVES));
  }

  @Test
  void visitorJoinsFromTheListAndComesBackWhenTheHostLeaves() throws Exception {
    setUp();
    SwingUtilities.invokeAndWait(() -> navigation.requestScreen(ScreenId.MULTIPLAYER));
    await(() -> !wires.isEmpty() && wires.getFirst().sentType("list"), "the list is asked for");
    FakeWire wire = wires.getFirst();
    wire.say("{\"type\":\"welcome\",\"playerId\":\"p2\"}");
    wire.say("{\"type\":\"worlds\",\"worlds\":[{\"id\":\"w1\",\"name\":\"fakeworld\","
        + "\"players\":1}]}");

    await(() -> {
      try {
        int[] size = new int[1];
        SwingUtilities.invokeAndWait(() -> size[0] = find(ScreenId.MULTIPLAYER, JList.class)
            .getModel().getSize());
        return size[0] == 1;
      } catch (Exception e) {
        return false;
      }
    }, "the world is listed");
    SwingUtilities.invokeAndWait(() -> {
      find(ScreenId.MULTIPLAYER, JList.class).setSelectedIndex(0);
      button(ScreenId.MULTIPLAYER, "Join").doClick();
    });
    await(() -> wire.sentType("join"), "joining is asked for");
    assertTrue(wire.lastOf("join").contains("\"worldId\":\"w1\""));

    wire.say("{\"type\":\"joined\",\"worldId\":\"w1\",\"name\":\"fakeworld\",\"seed\":42,"
        + "\"sky\":\"0.75,RAIN\"}");
    assertEquals(ScreenId.GAME, nextScreen(ScreenId.GAME));
    await(() -> wire.sentType("state"), "the visitor sends its state");
    wire.say("{\"type\":\"world\",\"players\":{\"p1\":\"100.0-250.0,moveleft\"},\"sky\":\"0.75,"
        + "RAIN\"}");

    wire.say("{\"type\":\"closed\",\"worldId\":\"w1\"}");
    assertEquals(ScreenId.MULTIPLAYER, nextScreen(ScreenId.MULTIPLAYER));
    await(() -> {
      try {
        boolean[] shown = new boolean[1];
        SwingUtilities.invokeAndWait(() -> shown[0] = shows(ScreenId.MULTIPLAYER,
            "The host left the world."));
        return shown[0];
      } catch (Exception e) {
        return false;
      }
    }, "the player is told why they are back");
  }

  @Test
  void theListSaysSoWhenTheServerCannotBeReached() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      navigation = new NavigationViewModel();
      panels = new PanelManager(null, null, saves, new TestStorage(), navigation, () -> {
        throw new IllegalStateException("no server");
      });
      navigation.requestScreen(ScreenId.MULTIPLAYER);
    });
    await(() -> {
      try {
        boolean[] shown = new boolean[1];
        SwingUtilities.invokeAndWait(() -> shown[0] = shows(ScreenId.MULTIPLAYER,
            "Could not connect to the server."));
        return shown[0];
      } catch (Exception e) {
        return false;
      }
    }, "the unreachable line shows");
  }

  @Test
  void saveAndQuitAfterHostingLeavesNoOtherPlayersInTheSave() throws Exception {
    setUp();
    SwingUtilities.invokeAndWait(() -> button(ScreenId.SAVES, "Load").doClick());
    assertEquals(ScreenId.GAME, nextScreen(ScreenId.GAME));
    SwingUtilities.invokeAndWait(() -> find(ScreenId.GAME, JCheckBox.class).doClick());
    await(() -> !wires.isEmpty() && wires.getFirst().sentType("host"), "the world is offered");
    FakeWire wire = wires.getFirst();
    wire.say("{\"type\":\"welcome\",\"playerId\":\"p1\"}");
    wire.say("{\"type\":\"hosted\",\"worldId\":\"w1\"}");
    wire.say("{\"type\":\"world\",\"players\":{\"p2\":\"5.0-5.0,idle\"},\"sky\":null}");
    await(() -> panels.currentWorld() != null
        && panels.currentWorld().getWorldState().getState().containsKey("p2"), "the visitor shows");

    quit();
    assertEquals(ScreenId.SAVES, nextScreen(ScreenId.SAVES));
    game.interactor.World saved = new game.interactor.World(testSaves.storage,
        new game.data.TextureFactory());
    saved.initialize(new common.InitializeGameData(true, WorldGenerator.SAMPLE, 0L, null));
    assertFalse(saved.getWorldState().getState().containsKey("p2"));
  }
}
