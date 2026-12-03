package menu.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

/**
 * The list of other players' worlds to join, reached from the title screen's Multiplayer button.
 *
 * <p>For now it is only the screen: nothing connects to the server yet, so the list is always
 * empty and says so. {@link #showServerUnreachable} is there for when it does connect, to say
 * the server cannot be reached. Back returns to the title screen.
 */
public final class MultiplayerMenuPanel extends BackgroundMenuPanel {

    private static final String BACKGROUND_PATH = "/textures/menu/save-background.png";
    private static final Color TEXT_COLOR = new Color(240, 235, 220);
    private static final Color BUTTON_BACKGROUND = new Color(55, 67, 86);
    private static final Color BUTTON_HOVER = new Color(77, 96, 120);

    private final JLabel serverUnreachable = new JLabel("Could not connect to the server.");

    /**
     * Creates the screen.
     *
     * @param onBack run when the player presses Back, to return to the title screen
     */
    public MultiplayerMenuPanel(Runnable onBack) {
        super(BACKGROUND_PATH, new GridBagLayout());
        setBackground(new Color(24, 29, 40));
        setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        JPanel card = new JPanel(new BorderLayout(0, 20));
        card.setBackground(new Color(34, 41, 55));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(151, 162, 176), 2),
                BorderFactory.createEmptyBorder(24, 32, 24, 32)));

        JLabel title = new JLabel("Multiplayer", SwingConstants.CENTER);
        title.setFont(new Font(Font.SERIF, Font.BOLD, 38));
        title.setForeground(TEXT_COLOR);
        card.add(title, BorderLayout.NORTH);

        JLabel listLabel = new JLabel("Worlds to join");
        listLabel.setForeground(TEXT_COLOR);
        JList<String> worlds = new JList<>();
        listLabel.setLabelFor(worlds);
        JScrollPane scroll = new JScrollPane(worlds);
        scroll.setPreferredSize(new Dimension(360, 160));
        JLabel empty = new JLabel("No worlds to join yet.");
        empty.setForeground(TEXT_COLOR);
        JPanel list = new JPanel(new BorderLayout(0, 8));
        list.setOpaque(false);
        list.add(listLabel, BorderLayout.NORTH);
        list.add(scroll, BorderLayout.CENTER);
        list.add(empty, BorderLayout.SOUTH);
        card.add(list, BorderLayout.CENTER);

        serverUnreachable.setForeground(TEXT_COLOR);
        serverUnreachable.setVisible(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        buttons.setOpaque(false);
        buttons.add(createButton("Back", onBack));
        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        footer.add(serverUnreachable, BorderLayout.NORTH);
        footer.add(buttons, BorderLayout.SOUTH);
        card.add(footer, BorderLayout.SOUTH);

        add(card);
    }

    /**
     * Shows or hides the line saying the server cannot be reached.
     *
     * @param unreachable true to show it
     */
    public void showServerUnreachable(boolean unreachable) {
        serverUnreachable.setVisible(unreachable);
    }

    private static JButton createButton(String text, Runnable onClick) {
        JButton button = new JButton(text);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        button.setForeground(TEXT_COLOR);
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setBackground(BUTTON_BACKGROUND);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(113, 129, 151)),
                BorderFactory.createEmptyBorder(10, 18, 10, 18)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setRolloverEnabled(true);
        button.getModel().addChangeListener(event -> {
            boolean hovering = button.isEnabled() && button.getModel().isRollover();
            button.setBackground(hovering ? BUTTON_HOVER : BUTTON_BACKGROUND);
        });
        button.addActionListener(event -> onClick.run());
        return button;
    }
}
