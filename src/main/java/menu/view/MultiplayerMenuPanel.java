package menu.view;

import game.serverAccess.MultiplayerSession.WorldInfo;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;

/**
 * The list of other players' worlds to join, reached from the title screen's Multiplayer button.
 *
 * <p>It shows the worlds it is given ({@link #showWorlds}) as "name · N players", and Join joins
 * the one chosen. A line says when the server cannot be reached, and a note can say why the
 * player is back here, such as the host having left. Back returns to the title screen.
 */
public final class MultiplayerMenuPanel extends BackgroundMenuPanel {

    private static final String BACKGROUND_PATH = "/textures/menu/save-background.png";
    private static final Color TEXT_COLOR = new Color(240, 235, 220);
    private static final Color BUTTON_BACKGROUND = new Color(55, 67, 86);
    private static final Color BUTTON_HOVER = new Color(77, 96, 120);

    private final JLabel serverUnreachable = new JLabel("Could not connect to the server.");
    private final JLabel note = new JLabel("");
    private final JLabel empty = new JLabel("No worlds to join yet.");
    private final DefaultListModel<WorldInfo> worldsModel = new DefaultListModel<>();
    private final JList<WorldInfo> worlds = new JList<>(worldsModel);
    private final JButton join;

    /**
     * Creates the screen.
     *
     * @param onBack run when the player presses Back, to return to the title screen
     * @param onJoin told the ID of the world the player chose to join
     */
    public MultiplayerMenuPanel(Runnable onBack, Consumer<String> onJoin) {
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
        listLabel.setLabelFor(worlds);
        worlds.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        worlds.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean selected, boolean focused) {
                return super.getListCellRendererComponent(
                        list, describe((WorldInfo) value), index, selected, focused);
            }
        });
        JScrollPane scroll = new JScrollPane(worlds);
        scroll.setPreferredSize(new Dimension(360, 160));
        empty.setForeground(TEXT_COLOR);
        JPanel list = new JPanel(new BorderLayout(0, 8));
        list.setOpaque(false);
        list.add(listLabel, BorderLayout.NORTH);
        list.add(scroll, BorderLayout.CENTER);
        list.add(empty, BorderLayout.SOUTH);
        card.add(list, BorderLayout.CENTER);

        serverUnreachable.setForeground(TEXT_COLOR);
        serverUnreachable.setVisible(false);
        note.setForeground(TEXT_COLOR);
        note.setVisible(false);
        join = createButton("Join", () -> {
            WorldInfo chosen = worlds.getSelectedValue();
            if (chosen != null) {
                onJoin.accept(chosen.id());
            }
        });
        join.setEnabled(false);
        worlds.addListSelectionListener(event -> join.setEnabled(worlds.getSelectedValue() != null));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        buttons.setOpaque(false);
        buttons.add(createButton("Back", onBack));
        buttons.add(join);
        JPanel lines = new JPanel(new BorderLayout(0, 4));
        lines.setOpaque(false);
        lines.add(serverUnreachable, BorderLayout.NORTH);
        lines.add(note, BorderLayout.SOUTH);
        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        footer.add(lines, BorderLayout.NORTH);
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

    /**
     * Shows the worlds there are to join, keeping the chosen one chosen if it is still there.
     *
     * @param list the worlds
     */
    public void showWorlds(List<WorldInfo> list) {
        WorldInfo chosen = worlds.getSelectedValue();
        worldsModel.clear();
        worldsModel.addAll(list);
        empty.setVisible(list.isEmpty());
        if (chosen != null) {
            for (int i = 0; i < worldsModel.size(); i++) {
                if (worldsModel.get(i).id().equals(chosen.id())) {
                    worlds.setSelectedIndex(i);
                }
            }
        }
        join.setEnabled(worlds.getSelectedValue() != null);
    }

    /**
     * Shows a note, such as why the player is back here; an empty one hides it.
     *
     * @param text the note
     */
    public void showNote(String text) {
        note.setText(text);
        note.setVisible(!text.isEmpty());
    }

    /**
     * Describes a world in the list, such as "fakeworld · 2 players".
     *
     * @param world the world
     * @return its name and how many players are in it
     */
    public static String describe(WorldInfo world) {
        return world.name() + " · " + world.players() + (world.players() == 1 ? " player" : " players");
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
