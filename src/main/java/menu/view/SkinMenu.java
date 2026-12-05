package menu.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;

/**
 * The list of skins, opened from the in-game menu. The one the player wears is marked; another is
 * only put on by Apply. The arrow keys choose, Enter applies, and Escape or M cancels.
 */
public final class SkinMenu extends JPanel {

  /**
   * A skin to choose from.
   *
   * @param id what the skin is called in the game
   * @param picture the player wearing it
   * @param width how wide to draw the picture, in pixels
   * @param height how high to draw the picture, in pixels
   */
  public record Option(String id, Image picture, int width, int height) {}

  private static final Color TEXT_COLOR = new Color(240, 235, 220);
  private static final Color CARD = new Color(34, 41, 55);
  private static final Color BORDER = new Color(151, 162, 176);
  private static final Color OPTION = new Color(46, 55, 73);
  private static final Color CHOSEN = new Color(66, 80, 106);
  private static final Color CHOSEN_BORDER = new Color(240, 196, 92);
  private static final Color WORN = new Color(76, 200, 96);

  private final List<OptionButton> options = new ArrayList<>();
  private final Consumer<String> onApply;

  /**
   * Creates the menu.
   *
   * @param skins the skins to choose from
   * @param onApply told the chosen skin's ID by Apply
   * @param onCancel run by Cancel
   */
  public SkinMenu(List<Option> skins, Consumer<String> onApply, Runnable onCancel) {
    this.onApply = Objects.requireNonNull(onApply);
    Objects.requireNonNull(onCancel);
    setLayout(new BorderLayout(0, 16));
    setBackground(CARD);
    setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 2),
            BorderFactory.createEmptyBorder(18, 24, 18, 24)));

    JLabel title = new JLabel("Skin", SwingConstants.CENTER);
    title.setFont(new Font(Font.SERIF, Font.BOLD, 26));
    title.setForeground(TEXT_COLOR);
    add(title, BorderLayout.NORTH);

    JPanel list = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
    list.setOpaque(false);
    ButtonGroup group = new ButtonGroup();
    for (Option skin : skins) {
      OptionButton button = new OptionButton(skin);
      options.add(button);
      group.add(button);
      list.add(button);
    }
    add(list, BorderLayout.CENTER);

    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    buttons.setOpaque(false);
    for (JComponent button :
        List.of(
            SaveMenuPanel.createButton("Cancel", onCancel),
            SaveMenuPanel.createButton("Apply", this::apply))) {
      button.setFocusable(false);
      buttons.add(button);
    }
    add(buttons, BorderLayout.SOUTH);

    setFocusable(true);
    bind(KeyEvent.VK_LEFT, () -> move(-1));
    bind(KeyEvent.VK_RIGHT, () -> move(1));
    bind(KeyEvent.VK_ENTER, this::apply);
    bind(KeyEvent.VK_ESCAPE, onCancel);
    bind(KeyEvent.VK_M, onCancel);
  }

  /**
   * Marks the skin the player wears, and chooses it.
   *
   * @param id the skin's ID
   */
  public void showWorn(String id) {
    for (OptionButton option : options) {
      option.worn = option.skin.id().equals(id);
      option.setSelected(option.worn);
    }
    repaint();
  }

  private void apply() {
    for (OptionButton option : options) {
      if (option.isSelected()) {
        onApply.accept(option.skin.id());
        return;
      }
    }
  }

  private void move(int by) {
    for (int i = 0; i < options.size(); i++) {
      if (options.get(i).isSelected()) {
        options.get(Math.floorMod(i + by, options.size())).setSelected(true);
        return;
      }
    }
  }

  private void bind(int keyCode, Runnable run) {
    String name = "key-" + keyCode;
    getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
        .put(KeyStroke.getKeyStroke(keyCode, 0), name);
    getActionMap()
        .put(
            name,
            new AbstractAction() {
              @Override
              public void actionPerformed(ActionEvent event) {
                run.run();
              }
            });
  }

  /** One skin of the list: the player wearing it, its name, and whether it is worn now. */
  private static final class OptionButton extends JToggleButton {

    private static final Dimension SIZE = new Dimension(140, 206);
    private static final int PICTURE_BOTTOM = 148;

    private final Option skin;
    private boolean worn;

    OptionButton(Option skin) {
      super(skin.id());
      this.skin = skin;
      setPreferredSize(SIZE);
      setFocusable(false);
      setContentAreaFilled(false);
      setBorderPainted(false);
      setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      try {
        g2.setColor(isSelected() || getModel().isRollover() ? CHOSEN : OPTION);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.setColor(isSelected() ? CHOSEN_BORDER : BORDER);
        g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
        if (isSelected()) {
          g2.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
        }
        // Enlarged without blurring the pixels.
        g2.setRenderingHint(
            RenderingHints.KEY_INTERPOLATION,
            RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(
            skin.picture(),
            (getWidth() - skin.width()) / 2,
            PICTURE_BOTTOM - skin.height(),
            skin.width(),
            skin.height(),
            null);
        g2.setRenderingHint(
            RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        write(g2, skin.id(), new Font(Font.SANS_SERIF, Font.BOLD, 16), TEXT_COLOR, 174);
        if (worn) {
          write(g2, "Current", new Font(Font.SANS_SERIF, Font.PLAIN, 12), WORN, 194);
        }
      } finally {
        g2.dispose();
      }
    }

    private void write(Graphics2D g2, String text, Font font, Color colour, int baseline) {
      g2.setFont(font);
      g2.setColor(colour);
      g2.drawString(text, (getWidth() - g2.getFontMetrics().stringWidth(text)) / 2, baseline);
    }
  }
}
