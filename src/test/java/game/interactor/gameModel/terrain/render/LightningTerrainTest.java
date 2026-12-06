package game.interactor.gamemodel.terrain.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LightningTerrainTest {

  private static final int VIEW_WIDTH = 800;
  private static final int VIEW_HEIGHT = 600;

  private final List<Runnable> queued = new ArrayList<>();
  private boolean withWater;

  private AreaImage fakePaint(int firstX, int firstY, int width, int height, TerrainLight light) {
    BufferedImage image = new BufferedImage(width * 64, height * 64, BufferedImage.TYPE_INT_ARGB);
    BufferedImage water =
        withWater
            ? new BufferedImage(width * 64, height * 64, BufferedImage.TYPE_INT_ARGB)
            : null;
    return new AreaImage(image, firstX * 64, firstY * 64, water);
  }

  private LightningTerrain delayed() {
    return new LightningTerrain(this::fakePaint, queued::add, VIEW_WIDTH, VIEW_HEIGHT, null);
  }

  private void runQueued() {
    List<Runnable> work = new ArrayList<>(queued);
    queued.clear();
    work.forEach(Runnable::run);
  }

  @Test
  void notReadyUntilThePictureIsPainted() {
    LightningTerrain lightning = delayed();
    TerrainLight strike = TerrainLight.lightningStrike(1);
    lightning.prepare(strike, 0, 0);
    assertFalse(lightning.isReadyFor(strike, 0, 0));
    lightning.setShowing(true);
    assertTrue(lightning.items(0).isEmpty(), "nothing to show yet");
    runQueued();
    assertTrue(lightning.isReadyFor(strike, 0, 0));
    assertFalse(lightning.isReadyFor(TerrainLight.lightningStrike(2), 0, 0), "another strike");
  }

  @Test
  void preparingTheSameStrikeAgainDoesNotRepaint() {
    LightningTerrain lightning = delayed();
    TerrainLight strike = TerrainLight.lightningStrike(1);
    lightning.prepare(strike, 0, 0);
    lightning.prepare(strike, 0, 0);
    assertEquals(1, queued.size(), "already being painted");
    runQueued();
    lightning.prepare(strike, 30, 20);
    assertTrue(queued.isEmpty(), "already painted, and still covers the view");
  }

  @Test
  void movingOutOfThePictureNeedsNewOne() {
    LightningTerrain lightning = delayed();
    TerrainLight strike = TerrainLight.lightningStrike(1);
    lightning.prepare(strike, 0, 0);
    runQueued();
    double withinMargin = (LightningTerrain.MARGIN_BLOCKS - 1) * 64;
    assertTrue(lightning.isReadyFor(strike, withinMargin, 0));
    double beyondMargin = (LightningTerrain.MARGIN_BLOCKS + 1) * 64;
    assertFalse(lightning.isReadyFor(strike, beyondMargin, 0));
    lightning.prepare(strike, beyondMargin, 0);
    assertEquals(1, queued.size(), "painted again around the new position");
  }

  @Test
  void showingCoversTheWholeViewAndHidingRemovesIt() {
    LightningTerrain lightning = delayed();
    TerrainLight strike = TerrainLight.lightningStrike(1);
    lightning.prepare(strike, 1000, -700);
    runQueued();
    lightning.setShowing(true);
    List<RenderableItem> shown = lightning.items(0);
    assertEquals(1, shown.size());
    RenderableItem picture = shown.get(0);
    int width = picture.texture().getWidth();
    final int height = picture.texture().getHeight();
    assertTrue(picture.x() - width / 2 <= 1000 - VIEW_WIDTH / 2);
    assertTrue(picture.x() + width / 2 >= 1000 + VIEW_WIDTH / 2);
    assertTrue(picture.y() <= -700 - VIEW_HEIGHT / 2);
    assertTrue(picture.y() + height >= -700 + VIEW_HEIGHT / 2);
    assertTrue(lightning.isShowing());
    lightning.setShowing(false);
    assertTrue(lightning.items(0).isEmpty());
    lightning.setShowing(true);
    assertSame(picture.texture(), lightning.items(0).get(0).texture(), "reused for a flicker");
  }

  @Test
  void theWaterGoesUnderTheLitTerrain() {
    withWater = true;
    LightningTerrain lightning = delayed();
    TerrainLight strike = TerrainLight.lightningStrike(1);
    lightning.prepare(strike, 0, 0);
    runQueued();
    lightning.setShowing(true);
    List<RenderableItem> shown = lightning.items(0);
    assertEquals(2, shown.size(), "water, then terrain");
    assertEquals(shown.get(0).y(), shown.get(1).y(), "both sit on the same ground");
  }

  @Test
  void strongerStrikesLightTheRipplesMore() {
    assertEquals(
        LightningTerrain.MAX_RIPPLE_LAYERS,
        LightningTerrain.rippleLayers(TerrainLight.lightningStrike(1, 1)));
    assertTrue(
        LightningTerrain.rippleLayers(TerrainLight.lightningStrike(1, 0.75))
            < LightningTerrain.MAX_RIPPLE_LAYERS);
  }
}
