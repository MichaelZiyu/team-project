package game.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.World;
import game.interactor.inputData.PlayerCommand;
import java.awt.event.KeyEvent;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.Test;

class MenuKeyTest {

  @Test
  void mOpensTheMenu() {
    assertEquals(
        PlayerCommand.OtherCommandType.MENU,
        PlayerCommand.getCommand("+" + GameController.keyName(KeyEvent.VK_M)));
  }

  @Test
  void theControllerHandsTheMenuKeyToTheMenusNotTheWorld() throws Exception {
    AtomicInteger menuOpened = new AtomicInteger();
    World world = new World(new GameStorage(), new TextureFactory());
    GameController controller =
        new GameController(
            world,
            snapshot -> {},
            TestInputFactory.createInput(new String[] {"+m", "+esc"}),
            () -> {},
            menuOpened::incrementAndGet);
    controller.initializeGame(new InitializeGameData(false, "", 100L, "p"));

    // Escape opens the menu too; the game ends only when asked.
    controller.requestExit();
    assertTimeoutPreemptively(Duration.ofSeconds(2), controller::run);
    SwingUtilities.invokeAndWait(() -> {});

    assertEquals(2, menuOpened.get());
  }
}
