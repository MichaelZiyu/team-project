package game.interactor.gameModel.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.interactor.gameModel.core.PhysicsBody;
import game.interactor.gameModel.weather.Ground;
import org.junit.jupiter.api.Test;

class PhysicsBodyGroundTest {

  /** A 40×40 body. */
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

  /** Level 0 left of x = 64, the given level from there on. */
  private static Ground stepUpTo(int level) {
    return (blockX, blockY) -> blockX >= 1 ? level : 0;
  }

  private static Crate on(Ground ground, double x, double y) {
    Crate crate = new Crate(x, y);
    crate.setGround(ground);
    crate.tick();
    return crate;
  }

  private static void ticks(PhysicsBody body, int count) {
    for (int i = 0; i < count; i++) {
      body.tick();
    }
  }

  @Test
  void standsOnFlatGroundAtZero() {
    Crate crate = on(Ground.FLAT, 10, 10);
    assertEquals(0, crate.getElevation());
  }

  @Test
  void isLiftedOntoHighGroundAtOnce() {
    Crate crate = on(stepUpTo(1), 100, 10);
    assertEquals(32, crate.getElevation());
  }

  @Test
  void stopsAtTheBlocksEdgeNotHalfwayIn() {
    // 40 wide: its right side reaches x 64, where the higher ground starts, at x 44.
    Crate crate = on(stepUpTo(1), 20, 10);
    crate.setVelocity(new double[] {2, 0});
    ticks(crate, 20);
    double x = crate.getLocation()[0];
    assertTrue(x <= 44 && x >= 42, "stopped with its side at the edge: " + x);
    assertEquals(0, crate.getElevation());
  }


  @Test
  void slidesAlongAWall() {
    Crate crate = on(stepUpTo(1), 20, 10);
    crate.setVelocity(new double[] {2, 2});
    ticks(crate, 10);
    assertTrue(crate.getLocation()[0] <= 44);
    assertEquals(30, crate.getLocation()[1], 1e-9);
  }


  @Test
  void aJumpClimbsOneLevel() {
    Crate crate = on(stepUpTo(1), 20, 10);
    crate.setVelocity(new double[] {2, 0});
    crate.jump();
    ticks(crate, 60);
    assertTrue(crate.getLocation()[0] > 84, "all the way onto it");
    assertEquals(32, crate.getElevation());
  }


  @Test
  void aJumpNeverClimbsTwo() {
    Crate crate = on(stepUpTo(2), 20, 10);
    crate.setVelocity(new double[] {2, 0});
    crate.jump();
    ticks(crate, 40);
    assertTrue(crate.getLocation()[0] <= 44);
    assertEquals(0, crate.getElevation());
  }

  @Test
  void aJumpPeaksAtOneAndAQuarterLevels() {
    Crate crate = on(Ground.FLAT, 10, 10);
    crate.jump();
    double peak = 0;
    for (int tick = 0; tick < 30; tick++) {
      crate.tick();
      peak = Math.max(peak, crate.getElevation());
    }
    assertEquals(1.25 * Ground.STEP_PX, peak, 0.5);
  }


  @Test
  void peakClearsOneLevelOnly() {
    Crate crate = on(Ground.FLAT, 10, 10);
    crate.jump();
    double peak = 0;
    int landed = -1;
    for (int tick = 1; tick <= 30 && landed < 0; tick++) {
      crate.tick();
      peak = Math.max(peak, crate.getElevation());
      if (crate.getElevation() == 0) {
        landed = tick;
      }
    }
    assertTrue(peak > 32 && peak < 64, "peak " + peak);
    assertTrue(landed > 0, "lands within half a second");
  }

  @Test
  void noJumpInTheAir() {
    Crate crate = on(Ground.FLAT, 10, 10);
    crate.jump();
    ticks(crate, 3);
    crate.jump();
    ticks(crate, 27);
    assertEquals(0, crate.getElevation());
  }

  @Test
  void walksOffAnEdgeOnceClearOfItAndFalls() {
    Crate crate = on(stepUpTo(1), 100, 10);
    crate.setVelocity(new double[] {-2, 0});
    ticks(crate, 25);
    assertEquals(50, crate.getLocation()[0], 1e-9);
    assertEquals(32, crate.getElevation(), "still partly over the terrace");
    ticks(crate, 30);
    assertEquals(0, crate.getElevation());
  }


  @Test
  void knockbackCannotClimb() {
    Crate crate = on(stepUpTo(1), 20, 10);
    crate.knockBack(200, 0);
    ticks(crate, 30);
    assertTrue(crate.getLocation()[0] <= 44);
  }


  @Test
  void inACaveTheGroundIsIgnored() {
    Crate crate = on(stepUpTo(1), 100, 10);
    crate.setCollidable(false);
    crate.tick();
    assertEquals(0, crate.getElevation());
    crate.setLocation(20, 10);
    crate.setVelocity(new double[] {2, 0});
    ticks(crate, 30);
    assertTrue(crate.getLocation()[0] > 64);
  }

  @Test
  void standsOnTheHighestGroundUnderItsWidth() {
    // Its middle is over level 0, its right side over level 1.
    Crate crate = on(stepUpTo(1), 50, 10);
    assertEquals(32, crate.getElevation());
  }


  @Test
  void movesOnItsFirstTickOnHighGround() {
    Crate crate = new Crate(100, 10);
    crate.setGround(stepUpTo(1));
    crate.setVelocity(new double[] {2, 0});
    crate.tick();
    assertEquals(102, crate.getLocation()[0], 1e-9);
    assertEquals(32, crate.getElevation());
  }
}
