package game.interactor.gameModel.bullets;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.interactor.gameModel.combat.bullets.Trail;
import game.interactor.gameModel.core.Texture;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/** A laser trail is turned the exact way its bullet flew, as the world is seen, y running up. */
class TrailTest {

  private static final int SIZE = 101;

  /** A line along the picture's width, through its middle. */
  private static Texture along() {
    BufferedImage line = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
    for (int x = 5; x < SIZE - 5; x++) {
      for (int y = SIZE / 2 - 1; y <= SIZE / 2 + 1; y++) {
        line.setRGB(x, y, 0xFFFF8000);
      }
    }
    return new Texture(line, SIZE, SIZE);
  }

  private static boolean lit(Texture texture, int x, int y) {
    return (texture.getImage().getRGB(x, y) >>> 24) > 128;
  }

  @Test
  void flyingUpAndRightItsTrailRunsUpAndRightAsSeen() {
    Texture trail = new Trail(along()).between(new double[] {0, 0}, new double[] {100, 100});
    int c = SIZE / 2;
    // A picture's y runs down: up and to the right is above and right of the middle.
    assertTrue(lit(trail, c + 30, c - 30));
    assertTrue(lit(trail, c - 30, c + 30));
    assertTrue(!lit(trail, c + 30, c + 30));
    assertTrue(!lit(trail, c, c - 30));
  }

  @Test
  void flyingAtAShallowSlantItsTrailHasExactlyThatSlant() {
    Texture trail = new Trail(along()).between(new double[] {0, 0}, new double[] {100, -27});
    int c = SIZE / 2;
    double slope = 27.0 / 100; // Down as it goes right, as seen.
    assertTrue(lit(trail, c + 40, c + (int) Math.round(40 * slope)));
    assertTrue(!lit(trail, c + 40, c));
  }

  @Test
  void eitherWayAlongLooksTheSameAndIsTurnedOnce() {
    Trail trail = new Trail(along());
    Texture right = trail.between(new double[] {0, 0}, new double[] {50, 20});
    Texture left = trail.between(new double[] {50, 20}, new double[] {0, 0});
    assertSame(right.getImage(), left.getImage());
  }
}
