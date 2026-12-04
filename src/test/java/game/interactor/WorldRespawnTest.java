package game.interactor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.entityStates.StunState;
import game.interactor.inputData.PlayerCommand.OtherCommandType;
import game.settings.GameSettings;
import java.nio.file.Path;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldRespawnTest {

  @TempDir Path saves;
  private World world;

  @BeforeEach
  void startAWorld() {
    world = new World(new GameStorage(saves), new TextureFactory());
    world.initialize(new InitializeGameData(false, null, 42L, "me"));
  }

  private static Player player(World world) throws ReflectiveOperationException {
    var field = World.class.getDeclaredField("player");
    field.setAccessible(true);
    return (Player) field.get(world);
  }

  @Test
  void respawningRestoresThePlayerAtTheOrigin() throws ReflectiveOperationException {
    Player player = player(world);
    player.setLocation(900, -700);
    player.addStatus(new StunState());
    player.knockBack(100, 0);
    player.takeDamage(1000);
    world.tick();
    assertTrue(world.isPlayerDead());

    world.handlePlayerCommand(OtherCommandType.RESPAWN);
    assertFalse(world.isPlayerDead());
    assertEquals(GameSettings.PLAYER_HP, player.getStats().getHp());
    assertTrue(player.getStateMachine().getStatuses().isEmpty());
    world.tick();
    assertArrayEquals(new double[] {0, 0}, player.getLocation());
    assertTrue(player.isOnGround());
    assertFalse(player.isDead());
  }

  @Test
  void respawningLeavesTheCave() throws ReflectiveOperationException {
    world.getCaves().requestToggleNearest(1e5);
    world.tick();
    assertTrue(world.getCaves().isInCave());
    player(world).takeDamage(1000);

    world.handlePlayerCommand(OtherCommandType.RESPAWN);
    world.tick();
    assertFalse(world.getCaves().isInCave());
    assertTrue(player(world).isCollidable());
    assertArrayEquals(new double[] {0, 0}, player(world).getLocation());
  }

  @Test
  void aPlayerSavedDeadIsStillDeadWhenLoaded() throws ReflectiveOperationException {
    player(world).takeDamage(1000);
    new GameStorage(saves).saveGame("dead", world);
    World loaded = new World(new GameStorage(saves), new TextureFactory());
    loaded.initialize(new InitializeGameData(true, "dead", 0, null));
    assertTrue(loaded.isPlayerDead());
    loaded.handlePlayerCommand(OtherCommandType.RESPAWN);
    assertFalse(loaded.isPlayerDead());
  }
}
