package game.interactor.gameModel.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import game.data.TextureFactory;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entities.Player;
import game.interactor.outputData.RenderableData.RenderableItem;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EntitiesTest {

  private static RenderableItem picture(int y) {
    BufferedImage image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
    return new RenderableItem(new Texture(image, 10, 10), 0, y);
  }

  @Test
  void thingsStandingAmongTheCharactersAreSortedWithThemByDepth() {
    EntityScene entities = new EntityScene();
    Player player = new Player("me", new TextureFactory());
    player.loadTexture();
    entities.addEntity(player);
    RenderableItem behind = picture(0);
    RenderableItem inFront = picture(0);
    List<List<RenderableItem>> told = new ArrayList<>();
    entities.standAmong(
        (cameraX, cameraY, characters) -> {
          told.add(characters);
          return List.of(
              new StandingProps.Prop(inFront, -50), new StandingProps.Prop(behind, 50));
        });

    List<RenderableItem> drawn = entities.getRenderableLayers(0, 0, List.of()).get(0).items();

    assertEquals(3, drawn.size());
    assertSame(behind, drawn.get(0), "further up the screen: drawn first");
    assertEquals(0, drawn.get(1).y(), "the player, at the origin, between");
    assertSame(inFront, drawn.get(2), "nearer: drawn last, on top");
    assertEquals(1, told.get(0).size(), "the props are told where the characters are");
  }
}
