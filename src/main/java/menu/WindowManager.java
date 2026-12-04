package menu;

import java.awt.Dimension;
import java.awt.GraphicsDevice;
import java.awt.Rectangle;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.JPanel;

/** Owns the Swing frame and displays the panel selected by the application. */
public class WindowManager {

    private final JFrame frame;

    public static final int MIN_FRAME_WIDTH = 800;
    public static final int MAX_FRAME_WIDTH = 1600;
    public static final int MIN_FRAME_HEIGHT = 600;
    public static final int MAX_FRAME_HEIGHT = 900;

    /**default frame width and height*/
    public static int FRAME_WIDTH = MIN_FRAME_WIDTH;
    public static int FRAME_HEIGHT = MIN_FRAME_HEIGHT;

    /** The window's size when it is not full screen, as chosen in Settings. */
    private int windowedWidth = MIN_FRAME_WIDTH;
    private int windowedHeight = MIN_FRAME_HEIGHT;

    /** Whether the window fills the screen. */
    private boolean fullscreen;

    public WindowManager() {
        this.frame = initializeFrame();
    }

    public void setWindow(JPanel panel) {
        frame.setContentPane(panel);
        frame.revalidate();
        frame.repaint();
    }

    public void open() {
        frame.setVisible(true);
    }

    public void requestClose() {
        frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING));
    }

    /**
     * resize the frame to the given dimensions
     *
     * @param width the width of the frame to resize
     *
     * @param height the height of the frame to resize
     */
    public void setWindowSize(int width, int height) {
        windowedWidth = width;
        windowedHeight = height;
        if (fullscreen) {
            // Kept for when full screen is turned off.
            return;
        }
        frame.getRootPane().setPreferredSize(new Dimension(width, height));
        frame.pack();
        frame.setLocationRelativeTo(null);
        FRAME_WIDTH = width;
        FRAME_HEIGHT = height;
    }

    /**
     * initialize an exit-on-close JFrame by default sizes
     *
     * @return the JFrame initialized
     *
     */
    /**
     * Makes the window fill the screen, without its title bar, or puts it
     * back as a normal window at the size chosen in Settings. Games started
     * afterwards are drawn at the new size.
     *
     * @param on true to fill the screen
     */
    public void setFullscreen(boolean on) {
        if (on == fullscreen) {
            return;
        }
        GraphicsDevice screen = frame.getGraphicsConfiguration().getDevice();
        // The title bar can only be added or removed while the window is hidden.
        frame.dispose();
        FullScreenPopups.use(on);
        if (on) {
            frame.setUndecorated(true);
            screen.setFullScreenWindow(frame);
            Rectangle bounds = screen.getDefaultConfiguration().getBounds();
            FRAME_WIDTH = bounds.width;
            FRAME_HEIGHT = bounds.height;
            fullscreen = true;
        } else {
            screen.setFullScreenWindow(null);
            frame.setUndecorated(false);
            fullscreen = false;
            setWindowSize(windowedWidth, windowedHeight);
            frame.setVisible(true);
        }
    }

    /**
     * Returns whether the window fills the screen.
     *
     * @return true for full screen
     */
    public boolean isFullscreen() {
        return fullscreen;
    }

    /**
     * Returns the window's size when it is not full screen.
     *
     * @return the width and height chosen in Settings
     */
    public Dimension windowedSize() {
        return new Dimension(windowedWidth, windowedHeight);
    }

    private JFrame initializeFrame() {
        JFrame frame = new JFrame("My Game");

        frame.setSize(FRAME_WIDTH, FRAME_HEIGHT);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);

        return frame;
    }
}
