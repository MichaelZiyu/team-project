package game.interactor.gameModel.terrain.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.terrain.Biome;
import game.interactor.gameModel.terrain.BlockPos;
import game.interactor.gameModel.terrain.BlockType;
import game.interactor.gameModel.terrain.Chunk;
import game.interactor.gameModel.terrain.Terrain;
import game.interactor.gameModel.terrain.Tree;
import game.interactor.gameModel.terrain.Trees;
import game.interactor.outputData.RenderableData.RenderableItem;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.Test;

class TreeSpritesTest {

  private static final double FRAME = 1.0 / 60;

  /** Flat plains grass everywhere, at height 0. */
  private static final Terrain PLAINS =
      new Terrain() {
        @Override
        public BlockType blockAt(int blockX, int blockY) {
          return BlockType.GRASS;
        }

        @Override
        public int heightAt(int blockX, int blockY) {
          return 0;
        }

        @Override
        public Biome biomeAt(int blockX, int blockY) {
          return Biome.PLAINS;
        }

        @Override
        public Chunk chunkAt(int chunkX, int chunkY) {
          throw new UnsupportedOperationException();
        }

        @Override
        public BlockPos spawnPoint() {
          return new BlockPos(0, 0);
        }
      };

  private final Trees trees = new Trees(PLAINS, 9);
  private final Tree tree = trees.within(-60, -60, 60, 60).get(0);
  private final TreeSprites sprites =
      new TreeSprites(
          trees, new TreePainter(new TerrainImages(new TextureFactory())), 800, 600);

  /** The tree's trunk's middle, as drawn: where a character is in front of or behind it. */
  private final int trunkX = tree.blockX() * 64 + 32;
  private final int trunkY = tree.blockY() * 64 + 32;

  private static RenderableItem character(int x, int y) {
    BufferedImage image = new BufferedImage(45, 64, BufferedImage.TYPE_INT_ARGB);
    return new RenderableItem(new Texture(image, 45, 64), x, y);
  }

  private TreeSprites.Sprite ours(List<RenderableItem> characters) {
    for (TreeSprites.Sprite sprite : sprites.around(trunkX, trunkY, characters, 1, FRAME)) {
      if (sprite.item().x() == trunkX && sprite.depthY() == trunkY) {
        return sprite;
      }
    }
    throw new AssertionError("our tree is not there");
  }

  private static int mostSolid(TreeSprites.Sprite sprite) {
    BufferedImage image = sprite.item().texture().getImage();
    int most = 0;
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        most = Math.max(most, image.getRGB(x, y) >>> 24);
      }
    }
    return most;
  }

  @Test
  void eachTreeStandsAtTheMiddleOfItsTrunksTile() {
    TreeSprites.Sprite sprite = ours(List.of());
    assertEquals(trunkY, sprite.depthY());
    assertEquals(TreePainter.width(tree.shape()), sprite.item().texture().getWidth());
    assertEquals(
        tree.blockY() * 64 + TreePainter.bounds(tree.shape())[0], sprite.item().y(), "its bottom");
  }

  @Test
  void aTreeCoveringSomeoneBehindItFadesToSeeThroughThenBack() {
    List<RenderableItem> behind = List.of(character(trunkX, trunkY + 40));
    TreeSprites.Sprite sprite = ours(behind);
    for (int i = 0; i < 60; i++) {
      sprite = ours(behind);
    }
    assertTrue(mostSolid(sprite) < 200, "see-through: " + mostSolid(sprite));
    List<RenderableItem> inFront = List.of(character(trunkX, trunkY - 40));
    for (int i = 0; i < 60; i++) {
      sprite = ours(inFront);
    }
    assertEquals(255, mostSolid(sprite), "solid again with them in front");
  }

  @Test
  void fadingTakesMoreThanOneFrame() {
    TreeSprites.Sprite sprite = ours(List.of(character(trunkX, trunkY + 40)));
    int alpha = mostSolid(sprite);
    assertTrue(alpha > 200 && alpha < 255, "after a frame: " + alpha);
  }

  @Test
  void aTreeThatCoversNobodyStaysSolid() {
    List<RenderableItem> aside = List.of(character(trunkX + 600, trunkY + 40));
    TreeSprites.Sprite sprite = ours(aside);
    for (int i = 0; i < 60; i++) {
      sprite = ours(aside);
    }
    assertEquals(255, mostSolid(sprite));
  }

  @Test
  void anyCharacterBehindItFadesIt() {
    List<RenderableItem> two =
        List.of(character(trunkX, trunkY - 40), character(trunkX, trunkY + 40));
    TreeSprites.Sprite sprite = ours(two);
    for (int i = 0; i < 60; i++) {
      sprite = ours(two);
    }
    assertTrue(mostSolid(sprite) < 200, "the one behind it still needs to be seen");
  }

  @Test
  void treesGreyUnderACloudySky() {
    TreeSprites.Sprite sprite =
        sprites.around(trunkX, trunkY, List.of(), 0, FRAME).stream()
            .filter(s -> s.depthY() == trunkY && s.item().x() == trunkX)
            .findFirst()
            .orElseThrow();
    BufferedImage image = sprite.item().texture().getImage();
    int argb = image.getRGB(image.getWidth() / 2, image.getHeight() / 2);
    int red = argb >> 16 & 0xFF;
    int green = argb >> 8 & 0xFF;
    int blue = argb & 0xFF;
    assertEquals(red, green, 1);
    assertEquals(green, blue, 1);
  }
}
