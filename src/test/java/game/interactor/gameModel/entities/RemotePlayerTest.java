package game.interactor.gameModel.entities;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import org.junit.jupiter.api.Test;

class RemotePlayerTest {

  private static RemotePlayer player() {
    RemotePlayer player = new RemotePlayer("friend", new TextureFactory());
    player.loadTexture();
    return player;
  }

  @Test
  void itAppearsWhereTheServerFirstSaysItIs() {
    RemotePlayer player = player();
    player.moveTo(100, 200);
    assertArrayEquals(new double[] {100, 200}, player.getLocation());
  }

  @Test
  void itGlidesToANewPositionAndStops() {
    RemotePlayer player = player();
    player.moveTo(0, 0);
    player.moveTo(60, 0);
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
    RemotePlayer player = player();
    player.moveTo(0, 0);
    player.moveTo(RemotePlayer.SNAP_DISTANCE_PX + 1, 0);
    player.tick();
    assertEquals(RemotePlayer.SNAP_DISTANCE_PX + 1, player.getLocation()[0], 1e-9);
  }

  @Test
  void itShowsTheAnimationItIsTold() {
    RemotePlayer player = player();
    player.moveTo(0, 0);
    player.show("moveleft");
    player.tick();
    assertEquals("moveleft", player.stateManager.getAnimationName());
    player.show("rest");
    assertEquals("rest", player.stateManager.getAnimationName());
  }

  @Test
  void itsAnimationDoesNotMoveItItGlidesOnlyToWhereItIsTold() {
    RemotePlayer player = player();
    player.moveTo(5, 5);
    player.show("moveright");
    for (int i = 0; i < 30; i++) {
      player.tick();
    }
    assertArrayEquals(new double[] {5, 5}, player.getLocation(), 1e-9);
  }
}
