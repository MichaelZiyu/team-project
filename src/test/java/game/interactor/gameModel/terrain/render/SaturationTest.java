package game.interactor.gameModel.terrain.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

class SaturationTest {

  private static BufferedImage onePixel(int argb) {
    BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    image.setRGB(0, 0, argb);
    return image;
  }

  private static int spread(int argb) {
    int red = argb >> 16 & 0xFF;
    int green = argb >> 8 & 0xFF;
    int blue = argb & 0xFF;
    return Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue));
  }

  @Test
  void noSaturationIsGreyOfTheSameBrightness() {
    BufferedImage image = onePixel(0xFF40A020);
    ChunkPainter.desaturate(image, 0);
    int argb = image.getRGB(0, 0);
    assertEquals(0, spread(argb));
    // 0.299 * 64 + 0.587 * 160 + 0.114 * 32 = 116.8
    assertEquals(117, argb & 0xFF);
    assertEquals(0xFF, argb >>> 24, "see-through-ness kept");
  }

  @Test
  void fullSaturationChangesNothingAndHalfIsBetween() {
    BufferedImage full = onePixel(0xFF40A020);
    ChunkPainter.desaturate(full, 1);
    assertEquals(0xFF40A020, full.getRGB(0, 0));
    BufferedImage half = onePixel(0xFF40A020);
    ChunkPainter.desaturate(half, 0.5);
    int spread = spread(half.getRGB(0, 0));
    assertTrue(spread > 0 && spread < spread(0xFF40A020), "less colourful: " + spread);
  }

  @Test
  void theLightCarriesItsSaturationThroughCloudAndGoldenHour() {
    TerrainLight grey = TerrainLight.DEFAULT.withSaturation(0.4);
    assertEquals(0.4, grey.saturation());
    assertEquals(0.4, grey.overcast(0.5).saturation());
    assertEquals(0.4, grey.withGolden(0.7).saturation());
    assertEquals(1, TerrainLight.DEFAULT.saturation());
    assertThrows(IllegalArgumentException.class, () -> TerrainLight.DEFAULT.withSaturation(1.2));
  }

  @Test
  void aChangeInColourRepaintsTheTerrain() {
    TerrainLight full = TerrainLight.DEFAULT;
    assertTrue(TerrainChunks.noticeablyDifferent(full.withSaturation(0.9), full));
    assertTrue(TerrainChunks.noticeablyDifferent(full.withSaturation(0.97), full), "back to full");
    assertFalse(
        TerrainChunks.noticeablyDifferent(full.withSaturation(0.6), full.withSaturation(0.62)));
  }
}
