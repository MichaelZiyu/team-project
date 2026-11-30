package game.interactor.gameModel.terrain.render;

import game.data.LoadTextureBoundary;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads the terrain's images, each once, through the game's texture loader.
 *
 * <p>Each image is a texture folder under {@link #ROOT} among the game's resources, such as
 * {@code "grass"} for {@code textures/terrain/grass}; its first frame is the image.
 */
public final class TerrainImages {

  /** Where the terrain's texture folders are among the game's resources. */
  public static final String ROOT = "textures/terrain/";

  private final LoadTextureBoundary loader;
  private final Map<String, BufferedImage> cache = new ConcurrentHashMap<>();

  /**
   * Creates a loader for the terrain's images.
   *
   * @param loader loads texture folders from the game's resources
   */
  public TerrainImages(LoadTextureBoundary loader) {
    this.loader = loader;
  }

  /**
   * Returns the image in a texture folder, loading it the first time.
   *
   * @param folder a folder under {@link #ROOT}, such as {@code "grass"}
   * @return the folder's first frame
   * @throws IllegalArgumentException if the folder is not among the game's resources
   */
  BufferedImage get(String folder) {
    // The size asked for does not matter: the frame keeps its own.
    return cache.computeIfAbsent(folder, key -> loader.loadTexture(ROOT + key, 64, 64).getImage());
  }

  /**
   * Returns whether a texture folder is among the game's resources.
   *
   * @param folder a folder under {@link #ROOT}
   * @return {@code true} if it is there
   */
  static boolean exists(String folder) {
    return TerrainImages.class.getResource("/" + ROOT + folder) != null;
  }
}
