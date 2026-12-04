package game.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import game.interactor.inputData.PlayerCommand;
import java.awt.event.KeyEvent;
import org.junit.jupiter.api.Test;

class KeyNameTest {

  @Test
  void keysAreNamedFromTheirCodesTheWayTheCommandMapSpellsThem() {
    assertEquals("w", GameController.keyName(KeyEvent.VK_W));
    assertEquals("a", GameController.keyName(KeyEvent.VK_A));
    assertEquals("7", GameController.keyName(KeyEvent.VK_7));
    assertEquals("esc", GameController.keyName(KeyEvent.VK_ESCAPE));
    assertEquals("shift", GameController.keyName(KeyEvent.VK_SHIFT));
    assertEquals("space", GameController.keyName(KeyEvent.VK_SPACE));
  }

  @Test
  void escapeAndShiftReachTheirCommands() {
    // These matched nothing on a Mac, where Java's display text for them is a symbol.
    assertEquals(
        PlayerCommand.OtherCommandType.MENU,
        PlayerCommand.getCommand("+" + GameController.keyName(KeyEvent.VK_ESCAPE)));
    assertEquals(
        PlayerCommand.MovementCommandType.RUN,
        PlayerCommand.getCommand("+" + GameController.keyName(KeyEvent.VK_SHIFT)));
  }

  @Test
  void keysTheGameDoesNotNameAreIgnored() {
    assertNull(GameController.keyName(KeyEvent.VK_F7));
  }
}
