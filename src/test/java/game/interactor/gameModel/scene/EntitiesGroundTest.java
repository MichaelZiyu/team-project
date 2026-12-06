package game.interactor.gameModel.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.weather.Ground;
import game.interactor.gameModel.core.Texture;
import game.interactor.outputData.RenderableData;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.Test;

class EntitiesGroundTest {

  private static final Ground ONE_UP = (blockX, blockY) -> 1;

  private static Player player() {
    Player player = new Player("p", new TextureFactory());
    player.loadTexture();
    player.setLocation(10, 20);
    return player;
  }

  private static int drawnY(EntityScene entities) {
    List<RenderableData.Layer> layers = entities.getRenderableLayers(0, 0, List.of());
    return layers.get(0).items().get(0).y();
  }

  @Test
  void drawsCharactersLiftedByTheirGround() {
    EntityScene entities = new EntityScene();
    entities.addEntity(player());
    entities.standOn(ONE_UP);
    entities.tick(null);
    assertEquals(20 + 32, drawnY(entities));
  }

  @Test
  void newcomersGetTheGround() {
    EntityScene entities = new EntityScene();
    entities.standOn(ONE_UP);
    entities.addEntity(player());
    entities.tick(null);
    assertEquals(20 + 32, drawnY(entities));
  }

  @Test
  void coveringsAreDrawnJustOverTheirCharacter() {
    Texture piece = new Texture(new BufferedImage(7, 7, BufferedImage.TYPE_INT_ARGB), 7, 7);
    EntityScene entities = new EntityScene();
    entities.standAmong(new StandingProps() {
      @Override
      public List<Prop> propsAround(
          double cameraX, double cameraY, List<RenderableData.RenderableItem> characters) {
        return List.of();
      }

      @Override
      public List<Prop> coverings(List<Standing> characters) {
        // Hides the character further back.
        return characters.stream()
            .filter(character -> character.item().y() == 200 && character.elevation() == 0)
            .map(character -> new Prop(
                new RenderableData.RenderableItem(piece, 10, 200), character.item().y()))
            .toList();
      }
    });
    Player back = player();
    back.setLocation(10, 200);
    Player front = player();
    front.setLocation(10, 50);
    entities.addEntity(back);
    entities.addEntity(front);

    List<RenderableData.RenderableItem> drawn =
        entities.getRenderableLayers(0, 0, List.of()).get(0).items();
    assertEquals(List.of(200, 200, 50), drawn.stream().map(RenderableData.RenderableItem::y).toList());
    assertEquals(7, drawn.get(1).texture().getWidth(), "the covering, between the two");
  }
}
