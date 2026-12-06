package game.interactor.gameModel.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.outputData.commands.SoundCommand;
import game.interactor.gameModel.core.GameSettings;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A player's skin: what they look and sound like. */
class PlayerSkinTest {

  private Player player;

  @BeforeEach
  void newPlayer() {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(new TextureFactory());
    player = new Player("me", new TextureFactory());
    player.loadTexture();
    player.takeStartingItems();
  }

  @AfterEach
  void forgetEveryone() {
    InteractiveSystem.reset();
  }

  @Test
  void aNewPlayerWearsTheDefault() {
    assertEquals(Skin.DEFAULT, player.getSkin());
  }

  @Test
  void changingSkinLoadsItsPictures() {
    BufferedImage plain = player.getTexture().getImage();
    player.setSkin(Skin.GPT);
    assertEquals(Skin.GPT, player.getSkin());
    BufferedImage dragon = player.getTexture().getImage();
    assertNotSame(plain, dragon);
    player.setSkin(Skin.CLAUDE);
    assertNotSame(dragon, player.getTexture().getImage());
    player.setSkin(Skin.DEFAULT);
    assertSame(plain, player.getTexture().getImage(), "pictures already read are kept");
  }

  @Test
  void aSkinsActionsAreAsBigAsTheDefaults() {
    player.setSkin(Skin.CLAUDE);
    player.attack();
    player.tick();
    Texture attack = player.getTexture();
    assertEquals(player.getWidth() * 3, attack.getWidth());
    assertEquals(player.getHeight() * 2, attack.getHeight());
  }

  @Test
  void theDefaultLevelUpIsAsBigAsOtherActions() {
    player.gainExp(GameSettings.MAX_EXP);
    player.tick();
    assertEquals("levelup", player.getStateMachine().getAnimationName());
    assertEquals(player.getWidth() * 3, player.getTexture().getWidth());
  }

  @Test
  void aSkinsBiggerLevelUpIsDrawnPixelForPixel() {
    player.setSkin(Skin.GPT);
    player.gainExp(GameSettings.MAX_EXP);
    player.tick();
    assertEquals("levelup", player.getStateMachine().getAnimationName());
    Texture levelUp = player.getTexture();
    assertTrue(levelUp.getWidth() > player.getWidth() * 3, "more room than other actions");
    assertEquals(levelUp.getImage().getWidth(), levelUp.getWidth());
    assertEquals(levelUp.getImage().getHeight(), levelUp.getHeight());
  }

  @Test
  void aPlayerSoundsLikeTheirSkin() {
    player.setSkin(Skin.CLAUDE);
    player.gainExp(GameSettings.MAX_EXP);
    InteractiveSystem.tick();
    assertTrue(InteractiveSystem.getCommands().stream()
        .anyMatch(command -> command instanceof SoundCommand sound
            && sound.sound() == Sound.LEVEL_UP && sound.skin() == Skin.CLAUDE));
  }
}
