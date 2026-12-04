package game.interactor.gameModel.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
  void higherGroundBlocksWalking() {
    Crate crate = on(stepUpTo(1), 60, 10);
    crate.setVelocity(new double[] {2, 0});
    ticks(crate, 10);
    assertTrue(crate.getLocation()[0] < 64);
    assertEquals(0, crate.getElevation());
  }

  @Test
  void slidesAlongAWall() {
    Crate crate = on(stepUpTo(1), 60, 10);
    crate.setVelocity(new double[] {2, 2});
    ticks(crate, 10);
    assertTrue(crate.getLocation()[0] < 64);
    assertEquals(30, crate.getLocation()[1], 1e-9);
  }

  @Test
  void aJumpClimbsOneLevel() {
    Crate crate = on(stepUpTo(1), 60, 10);
    crate.setVelocity(new double[] {2, 0});
    crate.jump();
    ticks(crate, 40);
    assertTrue(crate.getLocation()[0] > 64);
    assertEquals(32, crate.getElevation());
  }

  @Test
  void aJumpNeverClimbsTwo() {
    Crate crate = on(stepUpTo(2), 60, 10);
    crate.setVelocity(new double[] {2, 0});
    crate.jump();
    ticks(crate, 40);
    assertTrue(crate.getLocation()[0] < 64);
    assertEquals(0, crate.getElevation());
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
  void walksOffAnEdgeAndFalls() {
    Crate crate = on(stepUpTo(1), 70, 10);
    crate.setVelocity(new double[] {-2, 0});
    ticks(crate, 5);
    assertTrue(crate.getLocation()[0] < 64);
    ticks(crate, 20);
    assertEquals(0, crate.getElevation());
  }

  @Test
  void knockbackCannotClimb() {
    Crate crate = on(stepUpTo(1), 40, 10);
    crate.knockBack(200, 0);
    ticks(crate, 30);
    assertTrue(crate.getLocation()[0] < 64);
  }

  @Test
  void inACaveTheGroundIsIgnored() {
    Crate crate = on(stepUpTo(1), 100, 10);
    crate.setCollidable(false);
    crate.tick();
    assertEquals(0, crate.getElevation());
    crate.setLocation(40, 10);
    crate.setVelocity(new double[] {2, 0});
    ticks(crate, 20);
    assertTrue(crate.getLocation()[0] > 64);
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
