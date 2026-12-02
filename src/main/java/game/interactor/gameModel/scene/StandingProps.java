package game.interactor.gameModel.scene;

import game.interactor.outputData.RenderableData.RenderableItem;
import java.util.List;

/**
 * Things that stand in the world among the characters, such as trees, and are drawn together with
 * them, sorted by depth: whatever stands further up the screen is drawn first, behind.
 * {@link GameMap} gives its trees this way, and {@link Entities} sorts them in with the characters.
 */
public interface StandingProps {

  /**
   * A thing's picture, and the depth to sort it among the characters by.
   *
   * @param item the picture, placed in the world
   * @param depthY the world y it stands at; a character with its feet higher is behind it
   */
  record Prop(RenderableItem item, int depthY) {}

  /**
   * Returns the things standing around the camera, each told where the characters are, so that,
   * say, a tree can fade while it covers someone behind it.
   *
   * @param cameraX the camera's x position, in world pixels
   * @param cameraY the camera's y position, in world pixels
   * @param characters the characters, placed by their middle and their feet
   * @return the things, in any order
   */
  List<Prop> propsAround(double cameraX, double cameraY, List<RenderableItem> characters);
}
