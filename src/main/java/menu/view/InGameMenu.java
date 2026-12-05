package menu.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;

/**
 * The small menu laid over a game when the player presses M, for settings changed while
 * playing. For now it holds one: Activate multiplayer, with a dot that is green while the player
 * is connected to the server, and so could be joined, and red otherwise.
 *
 * <p>It only shows things: it reports the toggle, and is told how the connection stands. M or
 * Escape, pressed while it has the keyboard, closes it.
 */
public final class InGameMenu extends JPanel {

  /** How the connection to the multiplayer server stands. */
  public enum Connection {
    OFF,
    CONNECTING,
    CONNECTED,
    FAILED
  }

  private static final Color TEXT_COLOR = new Color(240, 235, 220);
  private static final Color CARD = new Color(34, 41, 55);
  private static final Color BORDER = new Color(151, 162, 176);
  static final Color CONNECTED_DOT = new Color(76, 200, 96);
  static final Color OFF_DOT = new Color(214, 64, 64);

  private final JCheckBox toggle = new JCheckBox("Activate multiplayer");
  private final JCheckBox debugToggle = new JCheckBox("Debug menu (weather + lighting)");
  private final JLabel status = new JLabel("", SwingConstants.LEFT);
  private final Dot dot = new Dot();
  private final JButton quitButton;

  /**
   * Creates the menu.
   *
   * @param onMultiplayerToggled told true when the player switches multiplayer on, false off
   * @param onClose run when the player presses M or Escape to close the menu
   */
  public InGameMenu(Consumer<Boolean> onMultiplayerToggled, Runnable onClose) {
    this(onMultiplayerToggled, on -> {}, onClose);
  }

  /**
   * Creates the menu with both multiplayer and debug menu toggles.
   *
   * @param onMultiplayerToggled told true when the player switches multiplayer on, false off
   * @param onDebugToggled told true when the player switches the debug menu on, false off
   * @param onClose run when the player presses M or Escape to close the menu
   */
  public InGameMenu(
      Consumer<Boolean> onMultiplayerToggled,
      Consumer<Boolean> onDebugToggled,
      Runnable onClose) {
    this(onMultiplayerToggled, onDebugToggled, onClose, () -> {});
  }

  /**
   * Creates the menu with its toggles and its Save and Quit button, but no skins.
   *
   * @param onMultiplayerToggled told true when the player switches multiplayer on, false off
   * @param onDebugToggled told true when the player switches the debug menu on, false off
   * @param onClose run when the player presses M or Escape to close the menu
   * @param onSaveAndQuit run by Save and Quit (Leave World for a visitor)
   */
  public InGameMenu(
      Consumer<Boolean> onMultiplayerToggled,
      Consumer<Boolean> onDebugToggled,
      Runnable onClose,
      Runnable onSaveAndQuit) {
    this(onMultiplayerToggled, onDebugToggled, onClose, onSaveAndQuit, () -> {});
  }

  /**
   * Creates the menu with its skins, but no wiki.
   *
   * @param onMultiplayerToggled told true when the player switches multiplayer on, false off
   * @param onDebugToggled told true when the player switches the debug menu on, false off
   * @param onClose run when the player presses M or Escape to close the menu
   * @param onSaveAndQuit run by Save and Quit (Leave World for a visitor)
   * @param onSkin run by Skin, to choose the player's skin
   */
  public InGameMenu(
      Consumer<Boolean> onMultiplayerToggled,
      Consumer<Boolean> onDebugToggled,
      Runnable onClose,
      Runnable onSaveAndQuit,
      Runnable onSkin) {
    this(onMultiplayerToggled, onDebugToggled, onClose, onSaveAndQuit, onSkin, () -> {});
  }

  /**
   * Creates the whole menu.
   *
   * @param onMultiplayerToggled told true when the player switches multiplayer on, false off
   * @param onDebugToggled told true when the player switches the debug menu on, false off
   * @param onClose run when the player presses M or Escape to close the menu
   * @param onSaveAndQuit run by Save and Quit (Leave World for a visitor)
   * @param onSkin run by Skin, to choose the player's skin
   * @param onWiki run by Wiki, to read about the game's weapons and mobs
   */
  public InGameMenu(
      Consumer<Boolean> onMultiplayerToggled,
      Consumer<Boolean> onDebugToggled,
      Runnable onClose,
      Runnable onSaveAndQuit,
      Runnable onSkin,
      Runnable onWiki) {
    Objects.requireNonNull(onDebugToggled);
    Objects.requireNonNull(onClose);
    setLayout(new BorderLayout(0, 14));
    setBackground(CARD);
    setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 2),
            BorderFactory.createEmptyBorder(18, 24, 18, 24)));

    JLabel title = new JLabel("Game menu", SwingConstants.CENTER);
    title.setFont(new Font(Font.SERIF, Font.BOLD, 26));
    title.setForeground(TEXT_COLOR);
    add(title, BorderLayout.NORTH);

    toggle.setOpaque(false);
    toggle.setForeground(TEXT_COLOR);
    toggle.setFocusable(false);
    toggle.addActionListener(event -> onMultiplayerToggled.accept(toggle.isSelected()));
    JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    row.setOpaque(false);
    row.add(toggle);
    row.add(dot);
    status.setForeground(TEXT_COLOR);

    debugToggle.setOpaque(false);
    debugToggle.setForeground(TEXT_COLOR);
    debugToggle.setFocusable(false);
    debugToggle.addActionListener(event -> onDebugToggled.accept(debugToggle.isSelected()));
    JPanel debugRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    debugRow.setOpaque(false);
    debugRow.add(debugToggle);

    JPanel options = new JPanel();
    options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));
    options.setOpaque(false);
    options.add(row);
    options.add(status);
    options.add(debugRow);
    JButton skinButton = SaveMenuPanel.createButton("Skin", Objects.requireNonNull(onSkin));
    skinButton.setFocusable(false);
    JButton wikiButton = SaveMenuPanel.createButton("Wiki", Objects.requireNonNull(onWiki));
    wikiButton.setFocusable(false);
    quitButton = SaveMenuPanel.createButton("Save and Quit", Objects.requireNonNull(onSaveAndQuit));
    quitButton.setFocusable(false);
    JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
    buttonRow.setOpaque(false);
    buttonRow.add(skinButton);
    buttonRow.add(wikiButton);
    buttonRow.add(quitButton);
    options.add(buttonRow);
    add(options, BorderLayout.CENTER);

    JLabel hint = new JLabel("M or Esc to close", SwingConstants.CENTER);
    hint.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
    hint.setForeground(BORDER);
    add(hint, BorderLayout.SOUTH);

    setFocusable(true);
    bindClose(KeyEvent.VK_M, onClose);
    bindClose(KeyEvent.VK_ESCAPE, onClose);
    showConnection(Connection.OFF);
  }

  /**
   * Shows how the connection stands: the dot, the line under it, and the toggle, which turns
   * itself off again if the connection failed.
   *
   * @param state how the connection stands
   */
  public void showConnection(Connection state) {
    dot.setColour(state == Connection.CONNECTED ? CONNECTED_DOT : OFF_DOT);
    status.setText(
        switch (state) {
          case CONNECTING -> "Connecting…";
          case FAILED -> "Could not connect to the server.";
          default -> "";
        });
    toggle.setSelected(state == Connection.CONNECTING || state == Connection.CONNECTED);
  }

  /**
   * Labels the quit button for a visitor, who leaves without saving, or for the world's owner.
   *
   * @param visiting true in someone else's world
   */
  public void setVisiting(boolean visiting) {
    quitButton.setText(visiting ? "Leave World" : "Save and Quit");
  }

  /** Updates the debug menu checkbox without firing its listener. */
  public void setDebugMenuVisible(boolean visible) {
    debugToggle.setSelected(visible);
  }

  /** Switches the toggle, as a click would; for tests. */
  void toggle() {
    toggle.doClick();
  }

  Color dotColour() {
    return dot.colour;
  }

  String statusText() {
    return status.getText();
  }

  boolean isToggleOn() {
    return toggle.isSelected();
  }

  private void bindClose(int keyCode, Runnable onClose) {
    String name = "close-" + keyCode;
    getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
        .put(KeyStroke.getKeyStroke(keyCode, 0), name);
    getActionMap()
        .put(
            name,
            new AbstractAction() {
              @Override
              public void actionPerformed(ActionEvent event) {
                onClose.run();
              }
            });
  }

  /** The round connection indicator. */
  private static final class Dot extends JComponent {

    private static final int SIZE = 14;
    private Color colour = OFF_DOT;

    Dot() {
      setPreferredSize(new Dimension(SIZE, SIZE));
    }

    void setColour(Color colour) {
      this.colour = colour;
      repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
      Graphics2D g2 = (Graphics2D) g.create();
      try {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(colour);
        g2.fillOval(0, 0, SIZE - 1, SIZE - 1);
      } finally {
        g2.dispose();
      }
    }
  }
}
