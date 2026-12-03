package game.interactor.gameModel.systems;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.PhysicsBody;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.entities.RemotePlayer;
import game.settings.GameSettings;
import java.util.List;
import org.junit.jupiter.api.Test;

class PhysicsSystemTest {

  /** Something in the world that is not a player. */
  private static final class Crate extends PhysicsBody {
    Crate(double x, double y) {
      setLocation(x, y);
    }

    @Override
    public int getWidth() {
      return 40;
    }

    @Override
    public int getHeight() {
      return 40;
    }
  }

  private static double[] afterOneTick(PhysicsBody body, PhysicsBody other) {
    new PhysicsSystem().tick(List.of(body, other));
    body.tick();
    other.tick();
    return body.getLocation();
  }

  @Test
  void overlappingBodiesArePushedApartFasterTheMoreTheyOverlap() {
    assertArrayEquals(
        new double[] {-GameSettings.COLLISION_SPEED / 4, 0},
        afterOneTick(new Crate(0, 0), new Crate(30, 0)),
        1e-9,
        "a quarter of the area overlaps");
    assertArrayEquals(
        new double[] {-GameSettings.COLLISION_SPEED / 2, 0},
        afterOneTick(new Crate(0, 0), new Crate(20, 0)),
        1e-9,
        "half of the area overlaps");
  }

  @Test
  void bodiesThatOnlyTouchStayWhereTheyAre() {
    assertArrayEquals(
        new double[] {0, 0}, afterOneTick(new Crate(0, 0), new Crate(40, 0)), 0);
  }

  @Test
  void bodiesInExactlyTheSamePlaceComeApart() {
    Crate a = new Crate(5, 5);
    Crate b = new Crate(5, 5);
    for (int i = 0; i < 120; i++) {
      afterOneTick(a, b);
    }
    double[] one = a.getLocation();
    double[] two = b.getLocation();
    assertTrue(Math.hypot(one[0] - two[0], one[1] - two[1]) > 35);
  }

  @Test
  void collisionsMoveThisComputersPlayerAndThingsButNotOtherPlayers() {
    Player me = new Player("me", new TextureFactory());
    me.setLocal();
    RemotePlayer friend = new RemotePlayer("friend", new TextureFactory());
    friend.moveTo(10, 0);
    afterOneTick(me, friend);
    assertTrue(me.getLocation()[0] < 0, "pushed away from the friend");
    assertArrayEquals(new double[] {10, 0}, friend.getLocation(), 0);

    Crate crate = new Crate(20, 0);
    afterOneTick(friend, crate);
    assertTrue(crate.getLocation()[0] > 20, "pushed away from the friend");
    assertArrayEquals(new double[] {10, 0}, friend.getLocation(), 0);
  }

  @Test
  void aBodyOutOfReachTouchesNothing() {
    Crate crate = new Crate(0, 0);
    crate.setCollidable(false);
    assertEquals(0, afterOneTick(crate, new Crate(20, 0))[0]);
  }
}
