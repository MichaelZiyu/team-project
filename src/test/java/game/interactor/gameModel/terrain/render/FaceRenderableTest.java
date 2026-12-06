package game.interactor.gamemodel.terrain.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import game.interactor.gamemodel.terrain.BlockType;
import org.junit.jupiter.api.Test;

class FaceRenderableTest {

  @Test
  void lowerStepsUseBlockTypesOwnFaceWhenItHasOne() {
    for (BlockType type : BlockType.values()) {
      String own = FaceRenderable.TEXTURE_FOLDER + "/" + type.getLabel();
      boolean hasOwn = TerrainImages.exists(own);
      String expected = hasOwn ? own : FaceRenderable.TEXTURE_FOLDER;
      assertEquals(expected, FaceRenderable.lowerStepFolder(type), type.toString());
      FaceRenderable lower = new FaceRenderable(0, 0, type, 0, false);
      assertEquals(expected, lower.imageFolder());
    }
  }

  @Test
  void theTopStepAlwaysUsesItsBlockTypesOwnImage() {
    FaceRenderable top = new FaceRenderable(0, 0, BlockType.GRASS, 1, true);
    assertEquals(FaceRenderable.TOP_STEP_TEXTURE_FOLDER + "grass", top.imageFolder());
  }
}
