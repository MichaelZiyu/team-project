package game.interactor.gamemodel.fixtures;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.outputdata.commands.SoundCommand;
import game.settings.GameSettings;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SavePointTest {

  private Player player;
  private SavePoint savePoint;

  @BeforeEach
  void startWithSavePoint() {
    InteractiveSystem.reset();
    player = new Player("me", new TextureFactory());
    player.setGround(Ground.FLAT);
    savePoint = new SavePoint(640, 384);
    savePoint.standOn(Ground.FLAT);
    savePoint.loadTexture(new TextureFactory());
    InteractiveSystem.register(savePoint);
  }

  @AfterEach
  void forgetEverything() {
    InteractiveSystem.reset();
  }

  private boolean soundOfLighting() {
    InteractiveSystem.tick();
    return InteractiveSystem.getCommands().stream().anyMatch(command ->
        command instanceof SoundCommand sound && sound.sound() == Sound.SAVE_POINT_LIGHT);
  }

  @Test
  void lightingItMakesItWherePlayerComesBackToLife() {
    player.setLocation(640 + GameSettings.SAVE_POINT_REACH - 1, 384);
    player.interact();
    double[] spot = {640, 384 - GameSettings.SAVE_POINT_RESPAWN_OFFSET};
    assertArrayEquals(spot, player.getRespawnPoint());
    assertTrue(savePoint.isRespawnPointOf(player));
    assertTrue(soundOfLighting());

    player.setLocation(-5000, 9000);
    player.takeDamage(1000);
    player.respawn();
    assertArrayEquals(spot, player.getLocation());
  }

  @Test
  void outOfReachNothingHappens() {
    player.setLocation(640 + GameSettings.SAVE_POINT_REACH + 1, 384);
    assertTrue(InteractiveSystem.findUsable(player).isEmpty());
    player.interact();
    assertArrayEquals(new double[] {0, 0}, player.getRespawnPoint());
    assertFalse(soundOfLighting());
  }

  @Test
  void usingItAgainOffersToTravelInsteadOfLightingItAgain() {
    player.setLocation(640, 384);
    player.interact();
    assertNull(player.takeTravelRequest(), "lit, not travelled from");
    InteractiveSystem.tick();
    InteractiveSystem.getCommands();
    player.letGoOfInteract();
    player.interact();
    assertFalse(soundOfLighting(), "it was theirs already");
    assertEquals(savePoint.getRespawnSpot(), player.takeTravelRequest());
    assertNull(player.takeTravelRequest(), "asked once");
  }

  @Test
  void aPlayerMayLightManyButRespawnsAtTheLastOnly() {
    SavePoint other = new SavePoint(640 + 3200, 384);
    other.standOn(Ground.FLAT);
    InteractiveSystem.register(other);
    player.setLocation(640, 384);
    player.interact();
    player.letGoOfInteract();
    player.setLocation(640 + 3200, 384);
    player.interact();
    assertTrue(savePoint.isLitBy(player));
    assertTrue(other.isLitBy(player));
    assertTrue(other.isRespawnPointOf(player));
    assertFalse(savePoint.isRespawnPointOf(player));
    assertEquals(List.of(savePoint.getRespawnSpot(), other.getRespawnSpot()),
        player.getLitSavePoints());
  }

  @Test
  void beingLitItIsGildedThenGolden() {
    savePoint.setLit(false);
    assertFalse(savePoint.isLit());
    var mossy = savePoint.getTexture();

    savePoint.setLit(true);
    assertTrue(savePoint.isGilding());
    int gilding = savePoint.getTexture().getDurationTicks();
    for (int i = 0; i < gilding - 1; i++) {
      savePoint.setLit(true);
      savePoint.tick();
    }
    assertTrue(savePoint.isGilding());
    savePoint.tick();
    assertFalse(savePoint.isGilding());
    assertTrue(savePoint.isLit());
    assertNull(savePoint.getSoundLoop(), "golden, it is silent");

    savePoint.setLit(false);
    assertEquals(mossy, savePoint.getTexture(), "put out, it is mossy again");
  }

  @Test
  void litAsItIsFirstSeenItIsGoldenAlready() {
    savePoint.setLit(true);
    assertTrue(savePoint.isLit());
    assertFalse(savePoint.isGilding());
  }

  @Test
  void theNearestWithinReachIsUsed() {
    SavePoint further = new SavePoint(640 + 200, 384);
    InteractiveSystem.register(further);
    player.setLocation(640 + 60, 384);
    assertEquals(savePoint, InteractiveSystem.findUsable(player).orElseThrow());
    player.setLocation(640 + 140, 384);
    assertEquals(further, InteractiveSystem.findUsable(player).orElseThrow());
  }
}
