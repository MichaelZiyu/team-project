package game.interactor.gameModel.scene.cave;

import game.interactor.gameModel.systems.InteractiveSystem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.terrain.CaveEntrance;
import game.interactor.gameModel.terrain.OverworldTerrain;
import game.interactor.outputData.RenderableData;
import game.interactor.gameModel.core.GameSettings;
import java.util.List;
import org.junit.jupiter.api.Test;

class CavesTest {

  private final OverworldTerrain terrain = OverworldTerrain.fromSeed(42L);
  private final Player player = new Player("me", new TextureFactory());
  private final Caves caves = new Caves(terrain, new TextureFactory(), () -> player, 800, 600);

  /** A cave entrance in the world, and the player standing in it. */
  private CaveEntrance standInAnEntrance() {
    List<CaveEntrance> near = terrain.caveEntrancesNear(0, 0, 200 * 64);
    assertFalse(near.isEmpty(), "the test world has a cave");
    CaveEntrance entrance = near.get(0);
    player.setLocation(entrance.centreX(), entrance.minY() * 64 + 1);
    return entrance;
  }

  private void tick(int times) {
    for (int i = 0; i < times; i++) {
      caves.tick(null);
    }
  }

  @Test
  void outsideACaveNothingHappensAndNothingIsDrawn() {
    player.setLocation(0.5, 0.5);
    caves.tick(null);
    assertFalse(caves.isInCave());
    assertTrue(caves.getRenderableLayers(0, 0, List.of()).isEmpty());
  }

  @Test
  void steppingOntoAnEntranceTakesThePlayerDownOntoTheCavesLedge() {
    standInAnEntrance();
    caves.tick(null);
    assertTrue(caves.isInCave());
    double[] at = player.getLocation();
    List<RenderableData.Layer> layers = caves.getRenderableLayers(at[0], at[1], List.of());
    assertEquals(2, layers.size(), "the cave, then the darkness over the view");
    assertFalse(layers.get(0).screenFixed());
    assertTrue(layers.get(1).screenFixed());
    assertEquals(800, layers.get(1).items().get(0).texture().getWidth());
  }

  @Test
  void inACaveThePlayersKeysMoveTheirBodyThere() {
    standInAnEntrance();
    caves.tick(null);
    tick(GameSettings.FPS);
    double before = player.getLocation()[0];
    player.startMovingRight();
    tick(GameSettings.FPS / 2);
    assertTrue(player.getLocation()[0] > before, "walked right along the ledge");
  }

  @Test
  void walkingLeftAtTheEndOfTheLedgeLeadsBackOutSouthOfTheEntrance() {
    CaveEntrance entrance = standInAnEntrance();
    caves.tick(null);
    player.startMovingLeft();
    tick(10 * GameSettings.FPS);
    assertFalse(caves.isInCave());
    assertEquals(entrance.centreX(), player.getLocation()[0], 1e-9);
    assertEquals(entrance.minY() * 64 - Caves.RETURN_SOUTH_PX, player.getLocation()[1], 1e-9);
    player.stopMovingLeft();
    caves.tick(null);
    assertFalse(caves.isInCave(), "not straight back in");
  }

  @Test
  void attackingInACaveIsShownAndKeepsThePlayerInPlace() {
    player.loadTexture();
    standInAnEntrance();
    caves.tick(null);
    assertFalse(InteractiveSystem.isPresent(player), "the others are up in the overworld");
    tick(GameSettings.FPS);
    double before = player.getLocation()[0];
    player.startMovingRight();
    player.attack();
    player.getStateMachine().tick();
    tick(5);
    assertEquals(before, player.getLocation()[0], 1e-9);
    assertTrue(
        caves.getRenderableLayers(before, 0, List.of()).get(0).items().stream()
            .anyMatch(item -> item.texture().getImage() == player.getTexture().getImage()),
        "the attack is drawn");
  }

  @Test
  void theKeysBecomeTheCavesMoves() {
    Player someone = new Player("you", new TextureFactory());
    someone.startMovingForward();
    someone.startMovingLeft();
    someone.startRunning();
    var input = Caves.input(someone.getStateMachine());
    assertTrue(input.up(), "W jumps or climbs");
    assertTrue(input.left());
    assertFalse(input.right());
    assertFalse(input.down());
    assertTrue(input.run());
  }
}
