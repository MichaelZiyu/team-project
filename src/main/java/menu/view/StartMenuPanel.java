package menu.view;

import menu.interface_adapter.start_menu.StartMenuViewModel;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

/**
 * Swing view for the title screen.
 * It extends {@code BackgroundMenuPanel}, observes {@code StartMenuViewModel}
 * for status messages, and invokes callbacks for Multiplayer, Start Game,
 * Settings, and Exit. Application startup binds Start Game to the browse controller.
 */

public class StartMenuPanel extends BackgroundMenuPanel  {

    // Put image at: src/main/resources/textures/menu/background.png
    private static final String BACKGROUND_PATH =
            "/textures/menu/start-menu-background.png";

    private static final Color FALLBACK_BACKGROUND =
            new Color(24, 29, 40);
    private static final Color CARD_BACKGROUND =
            new Color(34, 41, 55);
    private static final Color BUTTON_BACKGROUND =
            new Color(55, 67, 86);
    private static final Color BUTTON_HOVER =
            new Color(77, 96, 120);
    private static final Color TEXT_COLOR =
            new Color(240, 235, 220);

    /** The game's name, as the logo shows it. */
    static final String GAME_NAME = "Paper Minecraft";

    /** The logo: pixel art, drawn at whole multiples of its own size. */
    private static final String LOGO_PATH = "/textures/menu/title.png";
    static final int LOGO_WIDTH = 188;
    static final int LOGO_HEIGHT = 57;

    /** How many screen pixels each logo pixel takes when there is room. */
    static final int TITLE_SCALE = 3;

    /** The smallest the logo shrinks to on a small window. */
    static final int SMALLEST_TITLE_SCALE = 1;

    /** The logo at its own size; null if it could not be read, and the name is written instead. */
    private static final BufferedImage LOGO = readLogo();

    /** The text title's size when there is no logo, at the largest scale. */
    private static final int FALLBACK_FONT_SIZE = 38;

    private JLabel title;
    private JPanel card;

    /** The window size the title was last fitted to. */
    private Dimension fittedTo;

    public StartMenuPanel(
            StartMenuViewModel viewModel,
            Runnable onMultiplayer,
            Runnable onStart,
            Runnable onSettings,
            Runnable onExit) {

        super(BACKGROUND_PATH, new GridBagLayout());

        setBackground(FALLBACK_BACKGROUND);
        setBorder(new EmptyBorder(30, 30, 30, 30));

        JPanel menu = createMenu(onMultiplayer, onStart, onSettings, onExit);
        card = menu;
        JLabel status = new JLabel();
        status.setForeground(TEXT_COLOR);
        status.setAlignmentX(Component.CENTER_ALIGNMENT);
        status.setBorder(new EmptyBorder(12, 0, 0, 0));
        menu.add(status);
        viewModel.addMessageListener(message -> {
            status.setText(message);
            status.setVisible(!message.isEmpty());
        });

        // GridBagLayout centres the menu in the window.
        add(menu, new GridBagConstraints());
    }

    private JPanel createMenu(
            Runnable onMultiplayer,
            Runnable onStart,
            Runnable onSettings,
            Runnable onExit) {

        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(CARD_BACKGROUND);
        menu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(151, 162, 176), 2),
                new EmptyBorder(30, 35, 30, 35)
        ));

        title = new JLabel();
        title.setFont(new Font(Font.SERIF, Font.BOLD, FALLBACK_FONT_SIZE));
        title.setForeground(TEXT_COLOR);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.getAccessibleContext().setAccessibleName(GAME_NAME);
        showTitle(TITLE_SCALE);

        menu.add(title);
        menu.add(Box.createVerticalStrut(32));

        menu.add(createButton("Multiplayer", onMultiplayer));
        menu.add(Box.createVerticalStrut(12));

        menu.add(createButton("Start Game", onStart));
        menu.add(Box.createVerticalStrut(12));

        menu.add(createButton("Settings", onSettings));
        menu.add(Box.createVerticalStrut(12));

        menu.add(createButton("Exit", onExit));

        return menu;
    }

    private JButton createButton(String text, Runnable action) {
        JButton button = new JButton(text);

        Dimension size = new Dimension(250, 48);
        button.setPreferredSize(size);
        button.setMinimumSize(size);
        button.setMaximumSize(size);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);

        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        button.setForeground(TEXT_COLOR);
        button.setBackground(BUTTON_BACKGROUND);
        button.setOpaque(true);

        // Paint our own background to avoid platform-specific button fills.
        button.setContentAreaFilled(false);

        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(113, 129, 151)),
                new EmptyBorder(10, 18, 10, 18)
        ));
        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // Keep the focus indicator for keyboard navigation.
        button.setFocusPainted(true);

        button.addActionListener(event -> action.run());

        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                button.setBackground(BUTTON_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                button.setBackground(BUTTON_BACKGROUND);
            }
        });

        return button;
    }

    /**
     * Fits the menu into the window before laying it out. If the menu is
     * bigger than the window, the centring layout shrinks it to its minimum
     * size, which pushes the buttons off the bottom; so the title is made
     * smaller until the menu fits, down to {@link #SMALLEST_TITLE_SCALE}.
     */
    @Override
    public void doLayout() {
        Dimension size = getSize();
        // Changing the title lays the screen out again: fit once per window size.
        if (!size.equals(fittedTo) && size.width > 0 && size.height > 0) {
            fittedTo = size;
            fitTitle();
        }
        super.doLayout();
    }

    private void fitTitle() {
        Insets border = getInsets();
        int width = getWidth() - border.left - border.right;
        int height = getHeight() - border.top - border.bottom;
        for (int scale = TITLE_SCALE; scale >= SMALLEST_TITLE_SCALE; scale--) {
            showTitle(scale);
            // The card's layout remembers its children's sizes until told to forget them.
            card.invalidate();
            Dimension wanted = card.getPreferredSize();
            if (wanted.width <= width && wanted.height <= height) {
                return;
            }
        }
    }

    /** Shows the logo at a scale, or, without the logo, the name in a matching size. */
    private void showTitle(int scale) {
        if (LOGO == null) {
            title.setText(GAME_NAME);
            title.setFont(title.getFont().deriveFont((float) FALLBACK_FONT_SIZE * scale / TITLE_SCALE));
            return;
        }
        Icon current = title.getIcon();
        if (current == null || current.getIconWidth() != LOGO_WIDTH * scale) {
            title.setIcon(new ImageIcon(scaled(LOGO, scale)));
        }
    }

    /** Enlarges pixel art without blurring: each pixel becomes a square. */
    private static BufferedImage scaled(BufferedImage image, int scale) {
        BufferedImage big = new BufferedImage(
                image.getWidth() * scale, image.getHeight() * scale, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = big.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        graphics.drawImage(image, 0, 0, big.getWidth(), big.getHeight(), null);
        graphics.dispose();
        return big;
    }

    private static BufferedImage readLogo() {
        try (InputStream in = StartMenuPanel.class.getResourceAsStream(LOGO_PATH)) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException unreadable) {
            return null;
        }
    }
}
