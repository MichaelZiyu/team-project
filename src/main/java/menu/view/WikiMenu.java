package menu.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * The in-game wiki, opened from the in-game menu: on the left, its categories, such as weapons
 * and mobs; choosing one lists what is in it beside them; choosing one of those shows its page on
 * the right: its picture, moving if it moves, its figures beside it, and what is said about it
 * below. Escape or M goes back.
 */
public final class WikiMenu extends JPanel {

  /** A picture that may move: it is moved on as often as the game ticks while it is shown. */
  public interface Picture {

    /** Returns how it looks now. */
    Image image();

    /** Moves it on by a tick. */
    void advance();
  }

  /**
   * A figure on a page.
   *
   * @param label what it is
   * @param value how much
   */
  public record Stat(String label, String value) {}

  /**
   * A part of what a page says.
   *
   * @param heading its heading
   * @param text what it says
   */
  public record Section(String heading, String text) {}

  /**
   * A page.
   *
   * @param title what it is about
   * @param picture how that looks
   * @param stats its figures
   * @param sections what is said about it
   */
  public record Entry(String title, Picture picture, List<Stat> stats, List<Section> sections) {}

  /**
   * A category of pages.
   *
   * @param name its name, such as "Weapons"
   * @param entries its pages
   */
  public record Category(String name, List<Entry> entries) {}

  private static final Color TEXT_COLOR = new Color(240, 235, 220);
  private static final Color DIM_TEXT = new Color(190, 196, 206);
  private static final Color CARD = new Color(34, 41, 55);
  private static final Color PANE = new Color(27, 33, 45);
  private static final Color BORDER = new Color(151, 162, 176);
  private static final Color OPTION = new Color(46, 55, 73);
  private static final Color CHOSEN = new Color(66, 80, 106);
  private static final Color ACCENT = new Color(240, 196, 92);

  /** How big a page's picture is drawn at most, in pixels. */
  private static final int PICTURE_BOX = 120;

  private final JPanel categoryColumn = column();
  private final JPanel entryColumn = column();
  private final JScrollPane entryScroll = scroll(entryColumn);
  private final JPanel page = new PagePanel();
  private final JScrollPane pageScroll = scroll(page);
  private final PictureBox pictureBox = new PictureBox();
  private final Timer animation;

  private List<Category> categories = List.of();
  private Entry shown;

  /**
   * Creates the wiki, with nothing in it yet.
   *
   * @param ticksPerSecond how often a moving picture moves on
   * @param onBack run by Back, Escape or M
   */
  public WikiMenu(int ticksPerSecond, Runnable onBack) {
    Objects.requireNonNull(onBack);
    animation = new Timer(Math.max(1, 1000 / ticksPerSecond), event -> {
      if (shown != null) {
        shown.picture().advance();
        pictureBox.repaint();
      }
    });
    setLayout(new BorderLayout(0, 12));
    setBackground(CARD);
    setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(BORDER, 2),
        BorderFactory.createEmptyBorder(14, 18, 14, 18)));

    JLabel title = new JLabel("Wiki", SwingConstants.CENTER);
    title.setFont(new Font(Font.SERIF, Font.BOLD, 26));
    title.setForeground(TEXT_COLOR);
    add(title, BorderLayout.NORTH);

    JPanel lists = new JPanel(new BorderLayout(8, 0));
    lists.setOpaque(false);
    JScrollPane categoryScroll = scroll(categoryColumn);
    categoryScroll.setPreferredSize(new Dimension(104, 10));
    entryScroll.setPreferredSize(new Dimension(150, 10));
    entryScroll.setVisible(false);
    lists.add(categoryScroll, BorderLayout.WEST);
    lists.add(entryScroll, BorderLayout.CENTER);

    page.setBackground(PANE);
    page.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
    pageScroll.getViewport().setBackground(PANE);

    JPanel body = new JPanel(new BorderLayout(10, 0));
    body.setOpaque(false);
    body.add(lists, BorderLayout.WEST);
    body.add(pageScroll, BorderLayout.CENTER);
    add(body, BorderLayout.CENTER);

    JButton back = SaveMenuPanel.createButton("Back", onBack);
    back.setFocusable(false);
    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    buttons.setOpaque(false);
    JLabel hint = new JLabel("M or Esc to go back");
    hint.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
    hint.setForeground(BORDER);
    buttons.add(hint);
    buttons.add(back);
    add(buttons, BorderLayout.SOUTH);

    setFocusable(true);
    bind(KeyEvent.VK_ESCAPE, onBack);
    bind(KeyEvent.VK_M, onBack);
    showNothing();
  }

  /**
   * Fills the wiki: its manual, always the first category and opened at once, then the others.
   * No page is shown yet.
   *
   * @param manual how to play: the keys and what they do
   * @param categories what else is in it, in order
   */
  public void show(Category manual, List<Category> categories) {
    List<Category> all = new ArrayList<>();
    all.add(Objects.requireNonNull(manual));
    all.addAll(categories);
    this.categories = List.copyOf(all);
    categoryColumn.removeAll();
    ButtonGroup group = new ButtonGroup();
    JToggleButton first = null;
    for (Category category : this.categories) {
      JToggleButton button = option(category.name(), () -> openCategory(category));
      group.add(button);
      categoryColumn.add(button);
      categoryColumn.add(Box.createVerticalStrut(6));
      if (first == null) {
        first = button;
      }
    }
    first.setSelected(true);
    openCategory(manual);
  }

  /** Opens a category: lists its pages beside the categories. */
  void openCategory(Category category) {
    entryColumn.removeAll();
    ButtonGroup group = new ButtonGroup();
    for (Entry entry : category.entries()) {
      JToggleButton button = option(entry.title(), () -> openEntry(entry));
      group.add(button);
      entryColumn.add(button);
      entryColumn.add(Box.createVerticalStrut(6));
    }
    entryScroll.setVisible(true);
    showNothing();
    revalidate();
    repaint();
  }

  /** Shows a page on the right. */
  void openEntry(Entry entry) {
    shown = entry;
    page.removeAll();

    JPanel top = new JPanel(new BorderLayout(14, 0));
    top.setOpaque(false);
    top.add(pictureBox, BorderLayout.WEST);
    JPanel panel = new JPanel(new BorderLayout(0, 8));
    panel.setOpaque(false);
    JLabel name = new JLabel(entry.title());
    name.setFont(new Font(Font.SERIF, Font.BOLD, 24));
    name.setForeground(ACCENT);
    panel.add(name, BorderLayout.NORTH);
    panel.add(statsGrid(entry.stats()), BorderLayout.CENTER);
    top.add(panel, BorderLayout.CENTER);
    page.add(top, BorderLayout.NORTH);

    JPanel text = new JPanel();
    text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
    text.setOpaque(false);
    for (Section section : entry.sections()) {
      JLabel heading = new JLabel(section.heading());
      heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
      heading.setForeground(ACCENT);
      heading.setBorder(BorderFactory.createEmptyBorder(8, 0, 3, 0));
      text.add(heading);
      text.add(paragraph(section.text()));
    }
    page.add(text, BorderLayout.CENTER);
    page.revalidate();
    page.repaint();
    pageScroll.getVerticalScrollBar().setValue(0);
    // Once laid out, its paragraphs know how wide they are, and so how high.
    javax.swing.SwingUtilities.invokeLater(() -> {
      page.revalidate();
      page.repaint();
    });
  }

  /** Returns the page shown, or null for none; for tests. */
  Entry shownEntry() {
    return shown;
  }

  /** Returns the categories it holds; for tests. */
  List<Category> categories() {
    return categories;
  }

  /** Returns whether the list of a category's pages is shown; for tests. */
  boolean showsEntries() {
    return entryScroll.isVisible();
  }

  /** Big: most of what it is laid over. */
  @Override
  public Dimension getPreferredSize() {
    Container parent = getParent();
    if (parent != null && parent.getWidth() > 0 && parent.getHeight() > 0) {
      return new Dimension(parent.getWidth() * 92 / 100, parent.getHeight() * 90 / 100);
    }
    return new Dimension(760, 540);
  }

  /** Its pictures move only while it is seen. */
  @Override
  public void setVisible(boolean visible) {
    super.setVisible(visible);
    if (visible) {
      animation.start();
    } else {
      animation.stop();
    }
  }

  private void showNothing() {
    shown = null;
    page.removeAll();
    JLabel empty = new JLabel(categories.isEmpty() ? "" : "Choose a category, then an entry.");
    empty.setForeground(DIM_TEXT);
    empty.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 14));
    page.add(empty, BorderLayout.NORTH);
    page.revalidate();
    page.repaint();
  }

  private static JPanel statsGrid(List<Stat> stats) {
    JPanel grid = new JPanel(new GridBagLayout());
    grid.setOpaque(false);
    GridBagConstraints at = new GridBagConstraints();
    at.anchor = GridBagConstraints.WEST;
    at.insets = new Insets(2, 0, 2, 12);
    int row = 0;
    for (Stat stat : stats) {
      at.gridy = row++;
      at.gridx = 0;
      at.weightx = 0;
      JLabel label = new JLabel(stat.label());
      label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
      label.setForeground(DIM_TEXT);
      grid.add(label, at);
      at.gridx = 1;
      at.weightx = 1;
      JLabel value = new JLabel(stat.value());
      value.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
      value.setForeground(TEXT_COLOR);
      grid.add(value, at);
    }
    return grid;
  }

  private static JPanel column() {
    JPanel column = new JPanel();
    column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
    column.setBackground(PANE);
    column.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
    return column;
  }

  private static JScrollPane scroll(JComponent content) {
    JScrollPane scroll = new JScrollPane(content,
        ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
        ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    scroll.setBorder(BorderFactory.createLineBorder(BORDER));
    scroll.getViewport().setBackground(PANE);
    scroll.getVerticalScrollBar().setUnitIncrement(16);
    return scroll;
  }

  /** An entry of a list: highlighted while chosen. */
  private static JToggleButton option(String text, Runnable onChoose) {
    JToggleButton button = new JToggleButton(text);
    button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
    button.setForeground(TEXT_COLOR);
    button.setFocusable(false);
    button.setContentAreaFilled(false);
    button.setOpaque(true);
    button.setBackground(OPTION);
    button.setHorizontalAlignment(SwingConstants.LEFT);
    button.setAlignmentX(LEFT_ALIGNMENT);
    button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
    button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    button.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
    button.addItemListener(event -> {
      boolean chosen = button.isSelected();
      button.setBackground(chosen ? CHOSEN : OPTION);
      button.setBorder(chosen
          ? BorderFactory.createCompoundBorder(
              BorderFactory.createMatteBorder(0, 3, 0, 0, ACCENT),
              BorderFactory.createEmptyBorder(8, 7, 8, 10))
          : BorderFactory.createEmptyBorder(8, 10, 8, 10));
    });
    button.addActionListener(event -> onChoose.run());
    return button;
  }

  private void bind(int keyCode, Runnable action) {
    String name = "wiki-" + keyCode;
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

  /** A paragraph that wraps to the width of the page. */
  private static JTextArea paragraph(String text) {
    JTextArea area = new JTextArea(text) {
      /** As high as it is once wrapped to the width of what holds it. */
      @Override
      public Dimension getPreferredSize() {
        Container holder = getParent();
        if (holder != null && holder.getWidth() > 0) {
          setSize(holder.getWidth(), Short.MAX_VALUE);
        }
        return super.getPreferredSize();
      }
    };
    area.setLineWrap(true);
    area.setWrapStyleWord(true);
    area.setEditable(false);
    area.setFocusable(false);
    area.setOpaque(false);
    area.setForeground(TEXT_COLOR);
    area.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
    area.setAlignmentX(LEFT_ALIGNMENT);
    area.setBorder(BorderFactory.createEmptyBorder());
    return area;
  }

  /** The page: as wide as it is shown, so its paragraphs wrap there; scrolled up and down. */
  private static final class PagePanel extends JPanel implements Scrollable {

    PagePanel() {
      super(new BorderLayout(0, 14));
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
      return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
      return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
      return visible.height - 32;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
      return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
      return false;
    }
  }

  /** The page's picture, as big as fits, its pixels kept sharp. */
  private final class PictureBox extends JComponent {

    PictureBox() {
      setPreferredSize(new Dimension(PICTURE_BOX, PICTURE_BOX));
      setBorder(BorderFactory.createLineBorder(BORDER));
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      try {
        g2.setColor(CARD);
        g2.fillRect(0, 0, getWidth(), getHeight());
        Image image = shown == null ? null : shown.picture().image();
        if (image == null) {
          return;
        }
        int width = image.getWidth(null);
        int height = image.getHeight(null);
        if (width <= 0 || height <= 0) {
          return;
        }
        double fit = Math.min((getWidth() - 12.0) / width, (getHeight() - 12.0) / height);
        // Whole times bigger where it fits, so its pixels stay square.
        double scale = fit >= 1 ? Math.floor(fit) : fit;
        int drawnWidth = (int) Math.round(width * scale);
        int drawnHeight = (int) Math.round(height * scale);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(image, (getWidth() - drawnWidth) / 2, (getHeight() - drawnHeight) / 2,
            drawnWidth, drawnHeight, null);
      } finally {
        g2.dispose();
      }
    }
  }
}
