package game.interactor.gamemodel.worldmap;

import game.interactor.gamemodel.entitystates.Direction;
import game.interactor.gamemodel.terrain.TerrainCoordinates;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Draws a map of the world: its terrain, a colour for each kind of block, then its save points,
 * golden and glittering once lit, and its players, as arrows the way they face. Both the minimap
 * and the bigger map the player opens are drawn by it. Safe to use from any thread.
 */
public final class MapPainter {

  /** What is drawn where nothing is known, such as past the world's edge. */
  private static final Color UNKNOWN = new Color(18, 22, 28);

  private static final Color STONE = new Color(150, 152, 140);
  private static final Color MOSS = new Color(86, 112, 70);
  private static final Color GOLD = new Color(222, 170, 48);
  private static final Color BRIGHT_GOLD = new Color(255, 226, 120);
  private static final Color DARK_GOLD = new Color(122, 84, 18);
  private static final Color OUTLINE = new Color(24, 24, 24);
  private static final Color SPARKLE = new Color(255, 251, 214);
  private static final Color LOCAL = Color.WHITE;
  private static final Color OTHER = new Color(96, 200, 255);

  /** How many ticks each glitter of a lit save point lasts. */
  private static final int GLITTER_TICKS = 12;

  /** Where a lit save point glitters in turn, as shares of its mark's size from its middle. */
  private static final double[][] GLITTERS = {{0.35, -0.45}, {-0.4, -0.1}, {0.3, 0.2}};

  private final ChunkPictures tiles;
  private final int markSize;

  /**
   * Creates the painter.
   *
   * @param tiles the pictures of the terrain; where one is not ready, nothing is drawn yet
   * @param markSize how big save points and players are drawn, in pixels
   */
  public MapPainter(ChunkPictures tiles, int markSize) {
    this.tiles = tiles;
    this.markSize = markSize;
  }

  /**
   * Draws a map.
   *
   * @param graphics what to draw on, its top left corner the map's
   * @param view what part of the world the map shows
   * @param savePoints the save points to show
   * @param travellers the players to show, the last on top
   * @param tick the tick the map is drawn at, which the glitter goes by
   */
  public void paint(Graphics2D graphics, MapView view, List<SavePointMark> savePoints,
      List<TravellerMark> travellers, int tick) {
    paintTerrain(graphics, view);
    Graphics2D marks = (Graphics2D) graphics.create();
    marks.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    for (SavePointMark savePoint : savePoints) {
      paintSavePoint(marks, view.toMapX(savePoint.x()), view.toMapY(savePoint.y()),
          savePoint.lit(), tick);
    }
    for (TravellerMark traveller : travellers) {
      paintTraveller(marks, view.toMapX(traveller.x()), view.toMapY(traveller.y()),
          traveller.facing(), traveller.local());
    }
    marks.dispose();
  }

  /** Draws the terrain, each chunk's picture as big as the view's blocks. */
  private void paintTerrain(Graphics2D graphics, MapView view) {
    graphics.setColor(UNKNOWN);
    graphics.fillRect(0, 0, view.width(), view.height());
    int size = TerrainCoordinates.CHUNK_SIZE;
    int scale = view.pixelsPerBlock();
    int side = size * scale;
    for (int chunkX = Math.floorDiv(view.firstBlockX(), size);
         chunkX <= Math.floorDiv(view.lastBlockX(), size); chunkX++) {
      for (int chunkY = Math.floorDiv(view.firstBlockY(), size);
           chunkY <= Math.floorDiv(view.lastBlockY(), size); chunkY++) {
        int left = view.originX() + chunkX * side;
        int top = view.originY() - (chunkY + 1) * side;
        BufferedImage picture = tiles.chunk(chunkX, chunkY);
        if (picture != null) {
          graphics.drawImage(picture, left, top, side, side, null);
        }
      }
    }
  }

  /**
   * Draws a save point: a sword in a rock, mossy and grey, or golden with a glow and glitters
   * once lit.
   */
  void paintSavePoint(Graphics2D graphics, double x, double y, boolean lit, int tick) {
    double size = markSize;
    if (lit) {
      // A soft glow, slowly swelling and fading.
      double pulse = 0.5 + 0.5 * Math.sin(tick * 2 * Math.PI / 48);
      double glow = size * (0.9 + 0.2 * pulse);
      graphics.setColor(new Color(255, 214, 90, (int) (60 + 60 * pulse)));
      graphics.fill(new Ellipse2D.Double(x - glow / 2, y - glow / 2, glow, glow));
    }
    graphics.setStroke(new BasicStroke(Math.max(1f, (float) size / 10)));
    Ellipse2D rock = new Ellipse2D.Double(
        x - size * 0.45, y + size * 0.05, size * 0.9, size * 0.42);
    graphics.setColor(lit ? GOLD : MOSS);
    graphics.fill(rock);
    graphics.setColor(lit ? DARK_GOLD : OUTLINE);
    graphics.draw(rock);

    Path2D sword = new Path2D.Double();
    double blade = Math.max(1.5, size / 7);
    sword.append(new java.awt.geom.Rectangle2D.Double(
        x - blade / 2, y - size * 0.5, blade, size * 0.68), false);
    sword.append(new java.awt.geom.Rectangle2D.Double(
        x - size * 0.28, y - size * 0.22, size * 0.56, blade), false);
    graphics.setColor(lit ? BRIGHT_GOLD : STONE);
    graphics.fill(sword);
    graphics.setColor(lit ? DARK_GOLD : OUTLINE);
    graphics.setStroke(new BasicStroke(Math.max(0.8f, (float) size / 14)));
    graphics.draw(sword);

    if (lit) {
      int turn = Math.floorMod(tick / GLITTER_TICKS, GLITTERS.length);
      double within = Math.floorMod(tick, GLITTER_TICKS) / (double) GLITTER_TICKS;
      double reach = size * 0.32 * Math.sin(within * Math.PI);
      paintSparkle(graphics, x + GLITTERS[turn][0] * size, y + GLITTERS[turn][1] * size, reach);
    }
  }

  /** Draws a four-pointed sparkle. */
  private static void paintSparkle(Graphics2D graphics, double x, double y, double reach) {
    if (reach < 0.5) {
      return;
    }
    double waist = reach / 4;
    Path2D star = new Path2D.Double();
    star.moveTo(x, y - reach);
    star.lineTo(x + waist, y - waist);
    star.lineTo(x + reach, y);
    star.lineTo(x + waist, y + waist);
    star.lineTo(x, y + reach);
    star.lineTo(x - waist, y + waist);
    star.lineTo(x - reach, y);
    star.lineTo(x - waist, y - waist);
    star.closePath();
    graphics.setColor(SPARKLE);
    graphics.fill(star);
  }

  /** Draws a player: an arrow pointing the way they face, outlined so it shows on snow. */
  void paintTraveller(Graphics2D graphics, double x, double y, Direction facing, boolean local) {
    double size = markSize;
    // Pointing up the map, then turned the way they face.
    double[][] arrow = {{0, -0.55}, {0.42, 0.42}, {0, 0.18}, {-0.42, 0.42}};
    Polygon shape = new Polygon();
    for (double[] corner : arrow) {
      double across = corner[0] * size;
      double down = corner[1] * size;
      double turnedX = switch (facing) {
        case UP -> across;
        case DOWN -> -across;
        case RIGHT -> -down;
        case LEFT -> down;
      };
      double turnedY = switch (facing) {
        case UP -> down;
        case DOWN -> -down;
        case RIGHT -> across;
        case LEFT -> -across;
      };
      shape.addPoint((int) Math.round(x + turnedX), (int) Math.round(y + turnedY));
    }
    graphics.setColor(local ? LOCAL : OTHER);
    graphics.fillPolygon(shape);
    graphics.setColor(OUTLINE);
    graphics.setStroke(new BasicStroke(Math.max(1f, (float) size / 9)));
    graphics.drawPolygon(shape);
  }
}
