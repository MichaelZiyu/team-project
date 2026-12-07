package menu.view;

import game.interactor.outputdata.MapFrame;
import game.interactor.outputdata.MapObject;
import game.interactor.outputdata.MapObject.SavePointObject;
import game.interactor.outputdata.TravelOffer;
import game.interactor.outputdata.WorldAtlas;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * The map of the world laid over a game: a sidebar at the left, the map at the right. The map is
 * dragged about with the mouse, its land generated as it goes; a click on a save point or a player
 * chooses it, and a click on nothing chooses nothing. With one chosen, W, A, S and D choose the
 * nearest one of its kind that way. The sidebar tells about the save point chosen, and is empty
 * otherwise.
 *
 * <p>Opened with M, it is only to look at. Opened from a lit save point, it also offers to travel:
 * Transport takes the player to the lit save point chosen, where they come back to life from now
 * on. Either way, closing it closes its map, which forgets all it generated.
 */
public final class WorldMapMenu extends JPanel {

  private static final Color TEXT_COLOR = new Color(240, 235, 220);
  private static final Color DIM_TEXT = new Color(190, 196, 206);
  private static final Color CARD = new Color(34, 41, 55);
  private static final Color PANE = new Color(27, 33, 45);
  private static final Color BORDER = new Color(151, 162, 176);
  private static final Color GOLD = new Color(240, 196, 92);
  private static final Color RING = new Color(255, 232, 140);
  private static final Color LABEL_BACKGROUND = new Color(0, 0, 0, 170);
  private static final Color VOID = new Color(18, 22, 30);

  /** How quickly the map glides to what W, A, S or D chose: the share of the way each tick. */
  private static final double GLIDE = 0.2;

  /** How far the mouse moves, pressed, before it drags the map rather than clicks, in pixels. */
  private static final int DRAG_SLOP = 4;

  /** How many world pixels a block is. */
  private static final double BLOCK_PX = 64;

  private final Consumer<SavePointObject> onTransport;
  private final AtlasCanvas map = new AtlasCanvas();
  private final JLabel title = new JLabel("", SwingConstants.CENTER);
  private final JPanel side = new JPanel();
  private final JButton transport;
  private final Timer animation;

  private WorldAtlas atlas;

  /** The save point travelled from, or null if the map is only to look at. */
  private SavePointObject from;

  private MapObject chosen;

  /** Where the map's middle is now, in world pixels. */
  private double centreX;
  private double centreY;

  /** Where the map glides to, or null while it stays where it was dragged. */
  private double[] target;

  private int ticks;

  /**
   * Creates the menu, showing nothing yet.
   *
   * @param ticksPerSecond how often the map is drawn again, and its glitter moves on
   * @param onTransport run by Transport, with the lit save point chosen
   * @param onClose run by Close, M or Escape
   */
  public WorldMapMenu(
      int ticksPerSecond, Consumer<SavePointObject> onTransport, Runnable onClose) {
    this.onTransport = Objects.requireNonNull(onTransport);
    Objects.requireNonNull(onClose);
    animation = new Timer(Math.max(1, 1000 / ticksPerSecond), event -> step());
    setLayout(new BorderLayout(0, 12));
    setBackground(CARD);
    setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(BORDER, 2),
        BorderFactory.createEmptyBorder(14, 18, 14, 18)));

    title.setFont(new Font(Font.SERIF, Font.BOLD, 26));
    title.setForeground(GOLD);
    add(title, BorderLayout.NORTH);

    JPanel body = new JPanel(new BorderLayout(12, 0));
    body.setOpaque(false);
    side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
    side.setBackground(PANE);
    side.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(BORDER),
        BorderFactory.createEmptyBorder(12, 12, 12, 12)));
    side.setPreferredSize(new Dimension(210, 10));
    body.add(side, BorderLayout.WEST);
    map.setBorder(BorderFactory.createLineBorder(BORDER));
    body.add(map, BorderLayout.CENTER);
    add(body, BorderLayout.CENTER);

    JLabel hint = new JLabel(
        "Drag: move the map   Click: choose   W A S D: the next one that way   Esc: close");
    hint.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
    hint.setForeground(DIM_TEXT);
    JButton close = SaveMenuPanel.createButton("Close", onClose);
    close.setFocusable(false);
    transport = SaveMenuPanel.createButton("Transport", this::transport);
    transport.setFocusable(false);
    transport.setForeground(GOLD);
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    buttons.setOpaque(false);
    buttons.add(close);
    buttons.add(transport);
    JPanel bottom = new JPanel(new BorderLayout(10, 0));
    bottom.setOpaque(false);
    bottom.add(hint, BorderLayout.WEST);
    bottom.add(buttons, BorderLayout.EAST);
    add(bottom, BorderLayout.SOUTH);

    setFocusable(true);
    bind(KeyEvent.VK_W, () -> choose(0, 1));
    bind(KeyEvent.VK_A, () -> choose(-1, 0));
    bind(KeyEvent.VK_S, () -> choose(0, -1));
    bind(KeyEvent.VK_D, () -> choose(1, 0));
    bind(KeyEvent.VK_ESCAPE, onClose);
    bind(KeyEvent.VK_M, onClose);
  }

  /**
   * Shows a map to look at, around the player, nothing chosen. Whatever map it showed is closed.
   *
   * @param shown the map
   */
  public void showMap(WorldAtlas shown) {
    double[] home = shown.home();
    open(shown, null, null, home[0], home[1]);
    title.setText("Map");
  }

  /**
   * Shows a map to travel on, around the save point used, which is chosen. Whatever map it showed
   * is closed.
   *
   * @param offer the save point used, and the map
   */
  public void offerTravel(TravelOffer offer) {
    SavePointObject used = offer.from();
    open(offer.atlas(), used, used, used.x(), used.y());
    title.setText("Save Point");
  }

  private void open(WorldAtlas shown, SavePointObject travelFrom, MapObject choice,
      double x, double y) {
    closeMap();
    atlas = Objects.requireNonNull(shown);
    from = travelFrom;
    chosen = choice;
    centreX = x;
    centreY = y;
    target = null;
    ticks = 0;
    transport.setVisible(travelFrom != null);
    describeChosen();
  }

  /** Closes the map shown, if any, which forgets all it generated. */
  public void closeMap() {
    if (atlas != null) {
      atlas.close();
    }
    atlas = null;
    from = null;
    chosen = null;
    target = null;
  }

  /** Returns whether the map is to travel on; for tests. */
  boolean offersTravel() {
    return from != null;
  }

  /** Returns what is chosen, or null; for tests. */
  MapObject chosen() {
    return chosen;
  }

  /** Returns whether Transport may be pressed now; for tests. */
  boolean canTransport() {
    return transport.isVisible() && transport.isEnabled();
  }

  /** Returns the map's middle, in world pixels; for tests. */
  double[] centre() {
    return new double[] {centreX, centreY};
  }

  /** Chooses what is at a point of the map, or nothing if nothing is there. */
  void clickAt(int mapX, int mapY) {
    if (atlas != null) {
      chosen = atlas.objectAt(frame(), mapX, mapY);
      describeChosen();
    }
  }

  /** Moves the map as the mouse drags it, by a number of the map's pixels. */
  void dragBy(double dx, double dy) {
    if (atlas == null) {
      return;
    }
    target = null;
    double worldPerPixel = 1 / atlas.scale();
    MapFrame moved = atlas.keepInRange(
        frame().centredOn(centreX - dx * worldPerPixel, centreY + dy * worldPerPixel));
    centreX = moved.centreX();
    centreY = moved.centreY();
  }

  /** Chooses the nearest one of the kind chosen a way, if there is one, and glides to it. */
  void choose(int right, int up) {
    if (atlas == null || chosen == null) {
      return;
    }
    MapObject next = atlas.next(chosen, right, up);
    if (next != null) {
      chosen = next;
      MapFrame there = atlas.keepInRange(frame().centredOn(next.x(), next.y()));
      target = new double[] {there.centreX(), there.centreY()};
      describeChosen();
    }
  }

  /** Transport: travels to the lit save point chosen. */
  void transport() {
    if (canTransport() && chosen instanceof SavePointObject savePoint) {
      onTransport.accept(savePoint);
    }
  }

  private MapFrame frame() {
    return new MapFrame(centreX, centreY, Math.max(1, map.getWidth()),
        Math.max(1, map.getHeight()));
  }

  /** Tells about the save point chosen, if one is; and lets Transport take only to a lit one. */
  private void describeChosen() {
    side.removeAll();
    if (chosen instanceof SavePointObject savePoint) {
      describe(savePoint);
    }
    transport.setEnabled(chosen instanceof SavePointObject savePoint && savePoint.lit());
    // Its layout keeps the sizes of what was in it until told they changed.
    side.invalidate();
    side.revalidate();
    side.repaint();
    map.repaint();
  }

  private void describe(SavePointObject savePoint) {
    boolean used = from != null && savePoint.arrivalX() == from.arrivalX()
        && savePoint.arrivalY() == from.arrivalY();
    side.add(heading(used ? "This save point" : "Save point"));
    side.add(Box.createVerticalStrut(6));
    if (savePoint.lit()) {
      side.add(text("Lit", GOLD));
      side.add(text(from != null ? "Transport to go here," : "Lit save points can be",
          DIM_TEXT));
      side.add(text(from != null ? "and come back to life here" : "travelled between",
          DIM_TEXT));
    } else {
      side.add(text("Not lit yet", DIM_TEXT));
      side.add(text("Light it to travel here", DIM_TEXT));
    }
    side.add(Box.createVerticalStrut(18));
    side.add(heading("Respawning here"));
    side.add(Box.createVerticalStrut(6));
    if (savePoint.respawning().isEmpty()) {
      side.add(text("No one", DIM_TEXT));
    }
    for (String name : savePoint.respawning()) {
      side.add(text("• " + name, TEXT_COLOR));
    }
    side.add(Box.createVerticalStrut(18));
    side.add(heading(from != null ? "From this save point" : "From you"));
    side.add(Box.createVerticalStrut(6));
    side.add(text(blocksAway(savePoint), TEXT_COLOR));
  }

  /** Says how far a save point is from the one used, or else from the player, in blocks. */
  private String blocksAway(SavePointObject savePoint) {
    double[] origin = from != null ? new double[] {from.x(), from.y()} : atlas.home();
    long across = Math.round((savePoint.x() - origin[0]) / BLOCK_PX);
    long up = Math.round((savePoint.y() - origin[1]) / BLOCK_PX);
    String eastWest = across == 0 ? "" : Math.abs(across) + (across > 0 ? " E" : " W");
    String northSouth = up == 0 ? "" : Math.abs(up) + (up > 0 ? " N" : " S");
    String where = (northSouth + " " + eastWest).trim();
    return where.isEmpty() ? "Right here" : "Blocks away: " + where;
  }

  private static JLabel heading(String text) {
    JLabel label = new JLabel(text);
    label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
    label.setForeground(GOLD);
    label.setAlignmentX(LEFT_ALIGNMENT);
    return label;
  }

  private static JLabel text(String text, Color colour) {
    JLabel label = new JLabel(text);
    label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
    label.setForeground(colour);
    label.setAlignmentX(LEFT_ALIGNMENT);
    return label;
  }

  /** Moves the map's glitter on, and its middle towards what W, A, S or D chose. */
  private void step() {
    ticks++;
    if (target != null) {
      centreX += (target[0] - centreX) * GLIDE;
      centreY += (target[1] - centreY) * GLIDE;
      if (Math.abs(target[0] - centreX) < 1 && Math.abs(target[1] - centreY) < 1) {
        centreX = target[0];
        centreY = target[1];
        target = null;
      }
    }
    map.repaint();
  }

  /** Big: most of what it is laid over. */
  @Override
  public Dimension getPreferredSize() {
    Container parent = getParent();
    if (parent != null && parent.getWidth() > 0 && parent.getHeight() > 0) {
      return new Dimension(parent.getWidth() * 86 / 100, parent.getHeight() * 86 / 100);
    }
    return new Dimension(820, 560);
  }

  /** Its map is drawn again only while it is seen. */
  @Override
  public void setVisible(boolean visible) {
    super.setVisible(visible);
    if (visible) {
      animation.start();
    } else {
      animation.stop();
    }
  }

  private void bind(int keyCode, Runnable action) {
    String name = "map-" + keyCode;
    getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
        .put(KeyStroke.getKeyStroke(keyCode, 0), name);
    getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(keyCode, 0), name);
    getActionMap().put(name, new AbstractAction() {
      @Override
      public void actionPerformed(ActionEvent event) {
        action.run();
      }
    });
  }

  /**
   * The map itself: the land, a ring round what is chosen, the save point used labelled, and an
   * arrow at the edge towards what is chosen while it is out of sight. Dragged with the mouse;
   * clicked to choose.
   */
  private final class AtlasCanvas extends JComponent {

    /** Where the mouse was pressed, or last dragged to; null while it is not pressed. */
    private int[] pressedAt;
    private boolean dragging;

    AtlasCanvas() {
      setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
      MouseAdapter mouse = new MouseAdapter() {
        @Override
        public void mousePressed(MouseEvent event) {
          WorldMapMenu.this.requestFocusInWindow(); // Keeps W, A, S and D with the menu.
          pressedAt = new int[] {event.getX(), event.getY()};
          dragging = false;
        }

        @Override
        public void mouseDragged(MouseEvent event) {
          if (pressedAt == null) {
            return;
          }
          int dx = event.getX() - pressedAt[0];
          int dy = event.getY() - pressedAt[1];
          if (!dragging && Math.hypot(dx, dy) < DRAG_SLOP) {
            return;
          }
          dragging = true;
          setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
          dragBy(dx, dy);
          pressedAt = new int[] {event.getX(), event.getY()};
          repaint();
        }

        @Override
        public void mouseReleased(MouseEvent event) {
          if (pressedAt != null && !dragging) {
            clickAt(event.getX(), event.getY());
          }
          pressedAt = null;
          dragging = false;
          setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
      };
      addMouseListener(mouse);
      addMouseMotionListener(mouse);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
      int width = getWidth();
      int height = getHeight();
      graphics.setColor(VOID);
      graphics.fillRect(0, 0, width, height);
      if (atlas == null) {
        return;
      }
      MapFrame frame = frame();
      Graphics2D canvas = (Graphics2D) graphics.create();
      atlas.paint(canvas, frame, ticks);
      canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
          RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      if (from != null) {
        double[] here = atlas.toMap(frame, from.x(), from.y());
        label(canvas, "Here", here[0], here[1] + 24);
      }
      if (chosen != null) {
        double[] spot = atlas.toMap(frame, chosen.x(), chosen.y());
        if (spot[0] >= 0 && spot[0] < width && spot[1] >= 0 && spot[1] < height) {
          double pulse = 0.5 + 0.5 * Math.sin(ticks * 2 * Math.PI / 40);
          double radius = 15 + 3 * pulse;
          canvas.setStroke(new BasicStroke(2.5f));
          canvas.setColor(RING);
          canvas.draw(new Ellipse2D.Double(
              spot[0] - radius, spot[1] - radius, 2 * radius, 2 * radius));
        } else {
          pointTowards(canvas, spot, width, height);
        }
      }
      canvas.dispose();
    }

    /** Draws a gold arrow at the edge of the map, pointing at what is chosen beyond it. */
    private void pointTowards(Graphics2D canvas, double[] spot, int width, int height) {
      double middleX = width / 2.0;
      double middleY = height / 2.0;
      double dx = spot[0] - middleX;
      double dy = spot[1] - middleY;
      double reach = Math.min((middleX - 14) / Math.max(1e-9, Math.abs(dx)),
          (middleY - 14) / Math.max(1e-9, Math.abs(dy)));
      double x = middleX + dx * reach;
      double y = middleY + dy * reach;
      double length = Math.max(1e-9, Math.hypot(dx, dy));
      double ux = dx / length;
      double uy = dy / length;
      Polygon arrow = new Polygon();
      arrow.addPoint((int) Math.round(x + ux * 9), (int) Math.round(y + uy * 9));
      arrow.addPoint((int) Math.round(x - ux * 6 - uy * 7), (int) Math.round(y - uy * 6 + ux * 7));
      arrow.addPoint((int) Math.round(x - ux * 6 + uy * 7), (int) Math.round(y - uy * 6 - ux * 7));
      canvas.setColor(GOLD);
      canvas.fillPolygon(arrow);
      canvas.setColor(Color.BLACK);
      canvas.setStroke(new BasicStroke(1.2f));
      canvas.drawPolygon(arrow);
    }

    /** Writes a word in a dark box, centred on a point. */
    private void label(Graphics2D canvas, String word, double x, double y) {
      canvas.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
      FontMetrics metrics = canvas.getFontMetrics();
      int width = metrics.stringWidth(word) + 8;
      int height = metrics.getHeight() + 2;
      int left = (int) Math.round(x - width / 2.0);
      int top = (int) Math.round(y - height / 2.0);
      canvas.setColor(LABEL_BACKGROUND);
      canvas.fillRoundRect(left, top, width, height, 6, 6);
      canvas.setColor(TEXT_COLOR);
      canvas.drawString(word, left + 4, top + 1 + metrics.getAscent());
    }
  }
}
