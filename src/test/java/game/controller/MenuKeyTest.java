package game.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import common.InitializeGameData;
import game.TestStorage;
import game.data.TextureFactory;
import game.interactor.World;
import game.interactor.inputdata.PlayerCommand;
import java.awt.event.KeyEvent;
import game.interactor.outputdata.TravelOffer;
import game.interactor.outputdata.WorldAtlas;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class MenuKeyTest {

  @Test
  void mkeyOpensTheMapAndEscapeTheMenu() {
    assertEquals(
        PlayerCommand.OtherCommandType.MAP,
        PlayerCommand.getCommand("+" + GameController.keyName(KeyEvent.VK_M)));
    assertEquals(
        PlayerCommand.OtherCommandType.MENU,
        PlayerCommand.getCommand("+" + GameController.keyName(KeyEvent.VK_ESCAPE)));
  }

  @Test
  void theControllerHandsTheMenuAndMapKeysToTheMenusNotTheWorld() throws Exception {
    AtomicInteger menuOpened = new AtomicInteger();
    List<WorldAtlas> maps = new ArrayList<>();
    World world = new World(new TestStorage(), new TextureFactory());
    GameController controller =
        new GameController(
            world,
            snapshot -> {},
            TestInputFactory.createInput(new String[] {"+m", "+esc"}),
            () -> {},
            menuOpened::incrementAndGet,
            () -> {},
            new WorldMapScreens() {
              @Override
              public void showMap(WorldAtlas atlas) {
                maps.add(atlas);
              }

              @Override
              public void offerTravel(TravelOffer offer) {
                offer.atlas().close();
              }
            });
    controller.initializeGame(new InitializeGameData(false, "", 100L, "p"));

    // M opens the map, Escape the menu; the game ends only when asked.
    controller.requestExit();
    assertTimeoutPreemptively(Duration.ofSeconds(2), controller::run);
    SwingUtilities.invokeAndWait(() -> {});

    assertEquals(1, menuOpened.get());
    assertEquals(1, maps.size());
    maps.getFirst().close();
  }
}
