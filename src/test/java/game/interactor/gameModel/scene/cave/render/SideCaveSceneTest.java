package game.interactor.gameModel.scene.cave.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.scene.cave.SideCave;
import game.interactor.gameModel.scene.cave.render.SideCaveScene;
import game.interactor.outputData.RenderableData.RenderableItem;
import java.util.List;
import org.junit.jupiter.api.Test;

class SideCaveSceneTest {

  private final SideCave cave = new SideCave(7);
  private final SideCaveScene scene = new SideCaveScene(cave, new TextureFactory(), 800, 600);

  @Test
  void theDepthBehindComesFirstThenTheFrontFacesOverIt() {
    double x = cave.spawnPoint().blockX() * 64 + 32;
    double y = cave.spawnPoint().blockY() * 64;
    scene.update(x, y);
    List<RenderableItem> items = scene.items();
    assertEquals(scene.depth().item().texture(), items.get(0).texture(), "the depth, at the back");
    int piece = SideCaveScene.PIECE_BLOCKS * 64;
    for (RenderableItem item : items.subList(1, items.size())) {
      assertEquals(piece, item.texture().getWidth());
      assertEquals(0, Math.floorMod(item.y(), piece), "pieces sit on the world's grid");
    }
    assertTrue(items.size() > 1);
  }

  @Test
  void aPieceShowsRockAndLeavesOpenSpaceSeeThrough() {
    int spawnX = cave.spawnPoint().blockX();
    int spawnY = cave.spawnPoint().blockY();
    int piece = SideCaveScene.PIECE_BLOCKS;
    var image = scene.paintPiece(Math.floorDiv(spawnX, piece), Math.floorDiv(spawnY, piece));
    int column = Math.floorMod(spawnX, piece);
    int open = Math.floorMod(spawnY, piece);
    int pixelX = column * 64 + 32;
    // Image rows run down; block rows run up.
    assertEquals(0, image.getRGB(pixelX, image.getHeight() - open * 64 - 32) >>> 24, "open");
    if (open > 0) {
      assertEquals(
          255, image.getRGB(pixelX, image.getHeight() - (open - 1) * 64 - 32) >>> 24, "floor");
    }
  }
}
