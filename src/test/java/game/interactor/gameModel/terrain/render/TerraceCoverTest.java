package game.interactor.gamemodel.terrain.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.Test;

class TerraceCoverTest {

  private static final int CHUNK_HEIGHT = 1088;

  /** One painted chunk from x 0 to 1024 with its bottom at y 0; each pixel encodes its place. */
  private static final BufferedImage PAINTED = painted();

  private static final List<RenderableItem> CHUNKS =
      List.of(new RenderableItem(new Texture(PAINTED, 1024, CHUNK_HEIGHT), 512, 0));

  private static BufferedImage painted() {
    BufferedImage image = new BufferedImage(1024, CHUNK_HEIGHT, BufferedImage.TYPE_INT_ARGB);
    for (int x = 0; x < image.getWidth(); x++) {
      for (int y = 0; y < image.getHeight(); y++) {
        image.setRGB(x, y, 0xFF000000 | x << 12 | y);
      }
    }
    return image;
  }

  /** A 40×60 character, by the middle of its feet as drawn. */
  private static RenderableItem character(int x, int drawnFeetY) {
    BufferedImage image = new BufferedImage(40, 60, BufferedImage.TYPE_INT_ARGB);
    return new RenderableItem(new Texture(image, 40, 60), x, drawnFeetY);
  }

  /** Rows below the given one at the given level, the rest level 0. */
  private static Ground rowsInFront(int lastRow, int level) {
    return (blockX, blockY) -> blockY <= lastRow ? level : 0;
  }

  @Test
  void coversCharacterBehindRaisedTile() {
    List<RenderableItem> covers = TerraceCover.over(character(100, 70), 0, rowsInFront(0, 1),
        CHUNKS);
    assertEquals(1, covers.size());
    RenderableItem cover = covers.get(0);
    assertEquals(40, cover.texture().getWidth());
    assertEquals(26, cover.texture().getHeight());
    assertEquals(100, cover.x());
    assertEquals(70, cover.y());
    // Its top-left pixel is the chunk's at world (80, 95), which is image row 1088 - 96.
    assertEquals(PAINTED.getRGB(80, CHUNK_HEIGHT - 96), cover.texture().getImage().getRGB(0, 0));
  }

  @Test
  void notWhenStandingAsHigh() {
    assertTrue(TerraceCover.over(character(100, 102), 32, rowsInFront(0, 1), CHUNKS).isEmpty());
  }

  @Test
  void notWhenJumpingAbove() {
    assertTrue(TerraceCover.over(character(100, 110), 40, rowsInFront(0, 1), CHUNKS).isEmpty());
  }

  @Test
  void notByLevelGround() {
    assertTrue(TerraceCover.over(character(100, 70), 0, Ground.FLAT, CHUNKS).isEmpty());
  }

  @Test
  void findsHighTerracesFurtherInFront() {
    List<RenderableItem> covers = TerraceCover.over(character(100, 150), 0, rowsInFront(0, 3),
        CHUNKS);
    assertEquals(1, covers.size());
    assertEquals(150, covers.get(0).y());
    assertEquals(10, covers.get(0).texture().getHeight());
  }

  @Test
  void eachColumnSeparately() {
    List<RenderableItem> covers = TerraceCover.over(character(64, 70), 0, rowsInFront(0, 1),
        CHUNKS);
    assertEquals(2, covers.size());
    for (RenderableItem cover : covers) {
      assertEquals(20, cover.texture().getWidth());
    }
  }

  @Test
  void nothingWithoutPaintedChunk() {
    assertTrue(TerraceCover.over(character(100, 70), 0, rowsInFront(0, 1), List.of()).isEmpty());
  }

  @Test
  void cutsFromEveryChunkItOverlaps() {
    // A chunk below whose raised tiles reach up to y 128, into the first chunk's rows: both are
    // drawn there, the back chunk first, so both are cut, in that order.
    BufferedImage below = new BufferedImage(1024, 1152, BufferedImage.TYPE_INT_ARGB);
    List<RenderableItem> chunks = List.of(
        CHUNKS.get(0),
        new RenderableItem(new Texture(below, 1024, 1152), 512, -1024));
    List<RenderableItem> covers =
        TerraceCover.over(character(100, 70), 0, rowsInFront(0, 1), chunks);
    assertEquals(2, covers.size());
    assertEquals(PAINTED.getRGB(80, CHUNK_HEIGHT - 96),
        covers.get(0).texture().getImage().getRGB(0, 0));
    assertEquals(below.getRGB(80, 128 - 96), covers.get(1).texture().getImage().getRGB(0, 0));
  }
}
