package menu.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * The menu laid over a game while its player is dead. No key closes it: the player has to
 * respawn or quit.
 */
public final class DeathMenu extends JPanel {

  private static final Color TITLE_COLOR = new Color(226, 84, 84);
  private static final Color CARD = new Color(34, 41, 55);
  private static final Color BORDER = new Color(151, 162, 176);

  private final JButton quitButton;

  /**
   * Creates the menu.
   *
   * @param onRespawn run by Respawn
   * @param onSaveAndQuit run by Save and Quit (Leave World for a visitor)
   */
  public DeathMenu(Runnable onRespawn, Runnable onSaveAndQuit) {
    setLayout(new BorderLayout(0, 18));
    setBackground(CARD);
    setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 2),
            BorderFactory.createEmptyBorder(22, 36, 22, 36)));

    JLabel title = new JLabel("You died", SwingConstants.CENTER);
    title.setFont(new Font(Font.SERIF, Font.BOLD, 34));
    title.setForeground(TITLE_COLOR);
    add(title, BorderLayout.NORTH);

    JButton respawnButton =
        SaveMenuPanel.createButton("Respawn", Objects.requireNonNull(onRespawn));
    quitButton = SaveMenuPanel.createButton("Save and Quit", Objects.requireNonNull(onSaveAndQuit));
    respawnButton.setFocusable(false);
    quitButton.setFocusable(false);
    JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 10));
    buttons.setOpaque(false);
    buttons.add(respawnButton);
    buttons.add(quitButton);
    add(buttons, BorderLayout.CENTER);

    // It takes the keyboard from the game.
    setFocusable(true);
  }

  /**
   * Labels the quit button for a visitor, who leaves without saving, or for the world's owner.
   *
   * @param visiting true in someone else's world
   */
  public void setVisiting(boolean visiting) {
    quitButton.setText(visiting ? "Leave World" : "Save and Quit");
  }
}
