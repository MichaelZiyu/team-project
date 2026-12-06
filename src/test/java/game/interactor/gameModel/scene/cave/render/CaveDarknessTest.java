package game.interactor.gameModel.scene.cave.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;

import game.interactor.gameModel.scene.cave.render.CaveDarkness;
import org.junit.jupiter.api.Test;

class CaveDarknessTest {

  @Test
  void itIsLightestRightByThePlayerAndDarkestFarAway() {
    CaveDarkness darkness = new CaveDarkness(800, 600);
    BufferedImage image = darkness.texture().getImage();
    assertEquals(800, image.getWidth());
    assertEquals(600, image.getHeight());
    int byThePlayer = image.getRGB(400, 300 - CaveDarkness.LIGHT_ABOVE_FEET_PX) >>> 24;
    int corner = image.getRGB(0, 0) >>> 24;
    assertEquals(Math.round(CaveDarkness.LIT_OPACITY * 255), byThePlayer);
    assertEquals(Math.round(CaveDarkness.GLOOM_OPACITY * 255), corner);
    assertTrue(corner < 255, "the far cave stays just visible");
  }

  @Test
  void theLightFadesSmoothlyBetweenItsTwoRadii() {
    assertEquals(0, CaveDarkness.darknessAt(CaveDarkness.LIT_RADIUS_PX));
    assertEquals(1, CaveDarkness.darknessAt(CaveDarkness.DARK_RADIUS_PX));
    double middle = (CaveDarkness.LIT_RADIUS_PX + CaveDarkness.DARK_RADIUS_PX) / 2;
    assertEquals(0.5, CaveDarkness.darknessAt(middle), 1e-9);
  }
}
