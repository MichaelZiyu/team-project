package menu;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import common.InitializeGameData;
import game.WorldGenerator;
import game.data.TextureFactory;
import game.interactor.World;
import game.interactor.gamemodel.entities.Player;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import menu.interfaceadapter.navigation.NavigationViewModel;
import menu.interfaceadapter.navigation.ScreenId;
import menu.interfaceadapter.savelist.SaveListViewModel;
import menu.view.DeathMenu;
import menu.view.InGameMenu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Creating a world, playing it, Save and Quit, loading it again, and deleting it. */
class NewWorldFlowTest {

  @TempDir Path root;
  private final SaveListViewModel list = new SaveListViewModel();
  private final BlockingQueue<ScreenId> screens = new LinkedBlockingQueue<>();
  private NavigationViewModel navigation;
  private PanelManager panels;
  private TestSaves saves;

  private void setUp(TestSaves folder) throws Exception {
    saves = folder;
    SwingUtilities.invokeAndWait(() -> {
      navigation = new NavigationViewModel();
      panels = saves.panels(list, navigation);
      navigation.addScreenListener(screens::add);
    });
    screens.clear();
  }

  private static Stream<Component> all(Container in) {
    return Stream.of(in.getComponents()).flatMap(c ->
        Stream.concat(Stream.of(c), c instanceof Container k ? all(k) : Stream.empty()));
  }

  private JButton button(ScreenId screen, String text) {
    return all(panels.panelFor(screen))
        .filter(c -> c instanceof JButton b && text.equals(b.getText()))
        .map(JButton.class::cast).findFirst().orElseThrow();
  }

  private JTextField field(String name) {
    return all(panels.panelFor(ScreenId.NEW_WORLD))
        .filter(c -> c instanceof JTextField f && name.equals(f.getName()))
        .map(JTextField.class::cast).findFirst().orElseThrow();
  }

  private ScreenId next(ScreenId expected) throws Exception {
    ScreenId screen;
    do {
      screen = screens.poll(20, TimeUnit.SECONDS);
    } while (screen != null && screen != expected);
    return screen;
  }

  private void create(String name, String seed) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      navigation.requestScreen(ScreenId.NEW_WORLD);
      field("worldName").setText(name);
      field("seed").setText(seed);
      button(ScreenId.NEW_WORLD, "Create World").doClick();
    });
    assertEquals(ScreenId.GAME, next(ScreenId.GAME));
  }

  private void saveAndQuit() throws Exception {
    SwingUtilities.invokeAndWait(() -> button(ScreenId.GAME, "Save and Quit").doClick());
    assertEquals(ScreenId.SAVES, next(ScreenId.SAVES));
  }

  private World load(String name) {
    World world = new World(saves.storage, new TextureFactory());
    world.initialize(new InitializeGameData(true, name, 0L, null));
    return world;
  }

  @Test
  void createWorldMakesSaveAndStartsIt() throws Exception {
    setUp(TestSaves.empty(root));
    create("Farm", "5");
    assertTrue(Files.exists(saves.folder.resolve("Farm.dat")));
    saveAndQuit();
    assertEquals(List.of(new SaveListViewModel.Option("Farm", "Farm")), list.options());
    assertEquals(5L, load("Farm").getSeed());
  }

  @Test
  void takenNameGetsNumber() throws Exception {
    setUp(TestSaves.empty(root));
    create("Farm", "5");
    saveAndQuit();
    create("farm", "6");
    saveAndQuit();
    assertTrue(Files.exists(saves.folder.resolve("farm (2).dat")));
  }

  @Test
  void saveAndQuitKeepsWhereThePlayerStood() throws Exception {
    setUp(TestSaves.empty(root));
    create("Walk", "5");
    final double[] start = panels.currentWorld().getPlayerLocation().clone();
    SwingUtilities.invokeAndWait(() -> press(KeyEvent.KEY_PRESSED));
    Thread.sleep(400);
    SwingUtilities.invokeAndWait(() -> press(KeyEvent.KEY_RELEASED));
    Thread.sleep(200);
    World played = panels.currentWorld();
    saveAndQuit();
    double[] stood = played.getPlayerLocation();
    assertFalse(stood[0] == start[0] && stood[1] == start[1], "the player walked");
    assertArrayEquals(stood, load("Walk").getPlayerLocation(), 1e-9);
  }

  private <T extends Component> T inGame(Class<T> type) {
    return all(panels.panelFor(ScreenId.GAME)).filter(type::isInstance)
        .map(type::cast).findFirst().orElseThrow();
  }

  /** Returns whether time passes in the world being played. */
  private boolean timePasses() throws Exception {
    Thread.sleep(200); // Whatever was just pressed takes effect.
    String before = panels.currentWorld().getSky();
    Thread.sleep(200);
    return !before.equals(panels.currentWorld().getSky());
  }

  @Test
  void theInGameMenuPausesTheWorldUntilItIsClosed() throws Exception {
    setUp(TestSaves.empty(root));
    create("Pause", "5");
    assertTrue(timePasses());
    press(KeyEvent.KEY_PRESSED, KeyEvent.VK_ESCAPE);
    assertFalse(timePasses());
    assertTrue(inGame(InGameMenu.class).isVisible());
    SwingUtilities.invokeAndWait(() -> inGame(InGameMenu.class).getActionForKeyStroke(
        javax.swing.KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)).actionPerformed(null));
    assertTrue(timePasses());

    press(KeyEvent.KEY_PRESSED, KeyEvent.VK_ESCAPE);
    assertFalse(timePasses());
    killPlayer();
    awaitDeathMenu(true);
    assertTrue(timePasses(), "the death menu does not pause it");
    press(KeyEvent.KEY_PRESSED, KeyEvent.VK_ESCAPE);
    saveAndQuit();
  }

  private void awaitDeathMenu(boolean visible) throws Exception {
    for (int i = 0; i < 100 && inGame(DeathMenu.class).isVisible() != visible; i++) {
      Thread.sleep(50);
    }
    assertEquals(visible, inGame(DeathMenu.class).isVisible());
  }

  private void killPlayer() throws Exception {
    var player = World.class.getDeclaredField("player");
    player.setAccessible(true);
    ((Player) player.get(panels.currentWorld())).getStats().setHp(0);
  }

  private void pressRespawn() throws Exception {
    SwingUtilities.invokeAndWait(() -> all(inGame(DeathMenu.class))
        .filter(c -> c instanceof JButton b && "Respawn".equals(b.getText()))
        .map(JButton.class::cast).findFirst().orElseThrow().doClick());
  }

  @Test
  void dyingOpensTheDeathMenuEvenAfterQuittingUntilThePlayerRespawns() throws Exception {
    setUp(TestSaves.empty(root));
    create("Grave", "5");
    awaitDeathMenu(false);
    killPlayer();
    awaitDeathMenu(true);
    // The in-game menu's key cannot open anything over it.
    press(KeyEvent.KEY_PRESSED, KeyEvent.VK_M);
    Thread.sleep(200);
    assertFalse(inGame(InGameMenu.class).isVisible());

    saveAndQuit();
    SwingUtilities.invokeAndWait(() -> button(ScreenId.SAVES, "Load").doClick());
    assertEquals(ScreenId.GAME, next(ScreenId.GAME));
    awaitDeathMenu(true);

    pressRespawn();
    awaitDeathMenu(false);
    Thread.sleep(200);
    assertFalse(panels.currentWorld().isPlayerDead());
    assertFalse(inGame(DeathMenu.class).isVisible(), "it stays closed");
    killPlayer();
    awaitDeathMenu(true);
    saveAndQuit();
  }

  private void press(int id) {
    press(id, KeyEvent.VK_D);
  }

  private void press(int id, int keyCode) {
    GamePanel game = all(panels.panelFor(ScreenId.GAME)).filter(GamePanel.class::isInstance)
        .map(GamePanel.class::cast).findFirst().orElseThrow();
    KeyEvent key = new KeyEvent(game, id, System.currentTimeMillis(), 0, keyCode,
        KeyEvent.CHAR_UNDEFINED);
    for (var listener : game.getKeyListeners()) {
      if (id == KeyEvent.KEY_PRESSED) {
        listener.keyPressed(key);
      } else {
        listener.keyReleased(key);
      }
    }
  }

  @Test
  void deleteRemovesTheSave() throws Exception {
    setUp(TestSaves.withSampleWorld(root));
    SwingUtilities.invokeAndWait(() -> {
      list.setOptions(List.of(new SaveListViewModel.Option(WorldGenerator.SAMPLE,
          WorldGenerator.SAMPLE)));
      button(ScreenId.SAVES, "Delete World").doClick();
      button(ScreenId.SAVES, "Delete").doClick();
    });
    assertFalse(Files.exists(saves.folder.resolve(WorldGenerator.SAMPLE + ".dat")));
    assertEquals(List.of(), list.options());
  }

  @Test
  void backFromNewWorldGoesToTheTitleWhenThereAreNoSaves() throws Exception {
    setUp(TestSaves.empty(root));
    SwingUtilities.invokeAndWait(() -> {
      navigation.requestScreen(ScreenId.NEW_WORLD);
      button(ScreenId.NEW_WORLD, "Back").doClick();
    });
    assertEquals(ScreenId.TITLE, next(ScreenId.TITLE));
  }

  @Test
  void createNewWorldOnLoadWorldOpensFreshNewWorldScreen() throws Exception {
    setUp(TestSaves.withSampleWorld(root));
    SwingUtilities.invokeAndWait(() -> {
      field("worldName").setText("Old");
      button(ScreenId.SAVES, "Create New World").doClick();
      assertEquals("Untitled World", field("worldName").getText());
    });
    assertEquals(ScreenId.NEW_WORLD, next(ScreenId.NEW_WORLD));
  }
}
