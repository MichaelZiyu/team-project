package game.interactor.gamemodel.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gamemodel.entities.Player;
import game.interactor.outputdata.RenderableData;
import java.util.List;
import org.junit.jupiter.api.Test;

class HotbarTest {

  private static RenderableData.Layer draw(Player player, int width, int height) {
    Hotbar hotbar = new Hotbar(() -> player, new TextureFactory(), width, height);
    hotbar.loadTexture();
    List<RenderableData.Layer> layers = hotbar.getRenderableLayers(0, 0, List.of());
    assertEquals(1, layers.size());
    assertTrue(layers.get(0).screenFixed(), "the hotbar stays on the screen");
    return layers.get(0);
  }

  private static RenderableData.RenderableItem bar(RenderableData.Layer layer) {
    return layer.items().get(0);
  }

  @Test
  void drawsTheBarCentredAtTheBottom() {
    RenderableData.RenderableItem bar = bar(draw(new Player("me", new TextureFactory()), 800, 600));
    assertEquals(362, bar.texture().getWidth());
    assertEquals(42, bar.texture().getHeight());
    assertEquals(219, bar.x());
    assertEquals(554, bar.y());
  }

  @Test
  void drawsNoFrameAsNoSlotIsSelected() {
    Player player = new Player("me", new TextureFactory());
    assertEquals(1, draw(player, 800, 600).items().size(), "only the bar, while it is empty");
  }

  @Test
  void centresOnWiderView() {
    RenderableData.RenderableItem bar = bar(
        draw(new Player("me", new TextureFactory()), 1600, 900));
    assertEquals(619, bar.x());
    assertEquals(854, bar.y());
  }
}
