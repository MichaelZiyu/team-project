package game.interactor.gameModel.entities;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import org.junit.jupiter.api.Test;

class RemoteMotionTest {

  private static Player player() {
    Player player = new Player("friend", new TextureFactory());
    player.loadTexture();
    return player;
  }

  @Test
  void itAppearsWhereTheServerFirstSaysItIs() {
    Player player = player();
    player.follow(100, 200);
    assertArrayEquals(new double[] {100, 200}, player.getLocation());
  }

  @Test
  void itGlidesToANewPositionAndStops() {
    Player player = player();
    player.follow(0, 0);
    player.follow(60, 0);
    player.tick();
    double first = player.getLocation()[0];
    assertTrue(first > 0 && first < 60, "part of the way: " + first);
    for (int i = 0; i < 60; i++) {
      player.tick();
    }
    assertArrayEquals(new double[] {60, 0}, player.getLocation(), 1e-9);
  }

  @Test
  void itJumpsWhenItHasFallenFarBehind() {
    Player player = player();
    player.follow(0, 0);
    player.follow(RemoteMotion.SNAP_DISTANCE_PX + 1, 0);
    player.tick();
    assertEquals(RemoteMotion.SNAP_DISTANCE_PX + 1, player.getLocation()[0], 1e-9);
  }

  @Test
  void itShowsTheAnimationItIsTold() {
    Player player = player();
    player.follow(0, 0);
    player.show("moveleft");
    player.tick();
    assertEquals("moveleft", player.stateManager.getAnimationName());
    player.show("rest");
    assertEquals("rest", player.stateManager.getAnimationName());
  }

  @Test
  void itsAnimationDoesNotMoveItItGlidesOnlyToWhereItIsTold() {
    Player player = player();
    player.follow(5, 5);
    player.show("moveright");
    for (int i = 0; i < 30; i++) {
      player.tick();
    }
    assertArrayEquals(new double[] {5, 5}, player.getLocation(), 1e-9);
  }
}
