package game.interactor.gamemodel.scene;

import game.interactor.World;
import game.interactor.gamemodel.Texture;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.terrain.SavePointSites;
import game.interactor.gamemodel.worldmap.MapPainter;
import game.interactor.gamemodel.worldmap.MapView;
import game.interactor.gamemodel.worldmap.SavePointMark;
import game.interactor.gamemodel.worldmap.SavePointMarks;
import game.interactor.gamemodel.worldmap.TerrainMapTiles;
import game.interactor.gamemodel.worldmap.TravellerMark;
import game.interactor.outputdata.RenderableData;
import game.interactor.outputdata.RenderableData.RenderableItem;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * A map of the land around the local player, in the top left corner of the screen: the
 * terrain, a colour for each kind of block, the save points on it, golden and glittering once
 * lit, and the players, as arrows the way they face, the local player white in the middle. It is
 * not shown in a cave, which is not on it.
 */
public class Minimap extends Scene {
  private static final long serialVersionUID = 1L;

  /** How far from the screen's top and left edges it is, in pixels. */
  static final int MARGIN = 8;

  /** How big it is each way on screen, frame and all, in pixels. */
  static final int SIZE = 164;

  private static final int FRAME = 2;

  /** How many of its pixels a block takes up each way. */
  private static final int PIXELS_PER_BLOCK = 2;

  /** How big save points and players are drawn on it, in pixels. */
  private static final int MARK_SIZE = 11;

  private static final Color FRAME_COLOUR = new Color(225, 214, 182);
  private static final Color FRAME_SHADOW = new Color(0, 0, 0, 150);

  private final transient Supplier<? extends Player> player;
  private final transient Supplier<? extends Collection<? extends Player>> players;
  private final transient SavePointSites savePointSites;
  private final transient MapPainter painter;

  /** How many ticks it has been shown for, which the glitter of save points goes by. */
  private transient int ticks;

  /**
   * Creates the minimap.
   *
   * @param player returns the local player, around whom it shows the land, asked each frame
   * @param players returns every player in the world, asked each frame
   * @param tiles the pictures of the terrain
   * @param savePointSites where the save points stand
   */
  public Minimap(Supplier<? extends Player> player,
      Supplier<? extends Collection<? extends Player>> players, TerrainMapTiles tiles,
      SavePointSites savePointSites) {
    this.player = player;
    this.players = players;
    this.savePointSites = savePointSites;
    this.painter = new MapPainter(tiles, MARK_SIZE);
  }

  @Override
  public void tick(World world) {
    ticks++;
  }

  @Override
  public void loadTexture() {
  }

  /** Returns whether it is shown: not while the local player is in a cave. */
  boolean isShown() {
    Player local = player.get();
    return local != null && local.isCollidable();
  }

  @Override
  public List<RenderableData.Layer> getRenderableLayers(
      double cameraX, double cameraY, List<RenderableItem> characters) {
    if (!isShown()) {
      return List.of();
    }
    Player local = player.get();
    int inside = SIZE - 2 * FRAME;
    double[] feet = local.getLocation();
    MapView view = new MapView(feet[0], feet[1], inside, inside, PIXELS_PER_BLOCK);
    Collection<? extends Player> everyone = players.get();
    // A little past the edges, so that a save point half in it shows.
    List<SavePointMark> savePoints = SavePointMarks.within(savePointSites, everyone,
        view.firstBlockX() - 3, view.firstBlockY() - 3, view.lastBlockX(), view.lastBlockY());
    List<TravellerMark> travellers = new ArrayList<>();
    for (Player other : everyone) {
      if (other != local && other.isCollidable()) {
        travellers.add(markOf(other, false));
      }
    }
    travellers.add(markOf(local, true)); // On top of everyone else.

    BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = image.createGraphics();
    graphics.setColor(FRAME_SHADOW);
    graphics.fillRect(0, 0, SIZE, SIZE);
    Graphics2D map = (Graphics2D) graphics.create(FRAME, FRAME, inside, inside);
    painter.paint(map, view, savePoints, travellers, ticks);
    map.dispose();
    graphics.setColor(FRAME_COLOUR);
    graphics.setStroke(new BasicStroke(1));
    graphics.drawRect(FRAME - 1, FRAME - 1, inside + 1, inside + 1);
    graphics.dispose();
    return List.of(RenderableData.Layer.onScreen(
        List.of(new RenderableItem(new Texture(image, SIZE, SIZE), MARGIN, MARGIN))));
  }

  private static TravellerMark markOf(Player player, boolean local) {
    double[] feet = player.getLocation();
    return new TravellerMark(feet[0], feet[1], player.getStateMachine().getFacing(), local);
  }
}
