package game.interactor.gameModel.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.weather.Ground;
import game.interactor.outputData.RenderableData;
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

  private static int drawnY(Entities entities) {
    List<RenderableData.Layer> layers = entities.getRenderableLayers(0, 0, List.of());
    return layers.get(0).items().get(0).y();
  }

  @Test
  void drawsCharactersLiftedByTheirGround() {
    Entities entities = new Entities();
    entities.addEntity(player());
    entities.standOn(ONE_UP);
    entities.tick(null);
    assertEquals(20 + 32, drawnY(entities));
  }

  @Test
  void newcomersGetTheGround() {
    Entities entities = new Entities();
    entities.standOn(ONE_UP);
    entities.addEntity(player());
    entities.tick(null);
    assertEquals(20 + 32, drawnY(entities));
  }
}
