package menu;

import common.GameThreads;
import game.gameOutput.GameViewBoundary.ScreenItem;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Shows the game's frames.
 *
 * <p>Without a graphics card to help, scaling every image of a frame up to a high-resolution screen
 * is far too slow. Then the frame is put together away from the Swing thread, at the game's own size,
 * first ({@link #prepare}), and the Swing thread only has to scale the finished picture.
 */
public class GamePanel extends JPanel {

    // The renderer's latest frame, already placed on the screen, from the back to the front.
    private List<ScreenItem> frame = List.of();

    /** The latest frame put together, shown instead of its images; null if it was not. */
    private BufferedImage picture;

    /** The next picture, between prepare and setFrame; null if the frame's images are drawn. */
    private BufferedImage prepared;

    /** The picture before the latest, no longer shown, to put the next frame together in. */
    private BufferedImage spare;

    /**
     * Puts a frame together, if the graphics card will not do it. Called off the Swing thread,
     * before the frame is set, and not again until it has been.
     */
    public void prepare(List<ScreenItem> frame) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0 || isAccelerated()) {
            return;
        }
        if (spare == null || spare.getWidth() != width || spare.getHeight() != height) {
            spare = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        }
        // Each drawing thread draws its own strip of the picture.
        BufferedImage canvas = spare;
        CompletableFuture<?>[] strips = new CompletableFuture<?>[GameThreads.drawers()];
        for (int i = 0; i < strips.length; i++) {
            int top = height * i / strips.length;
            int bottom = height * (i + 1) / strips.length;
            strips[i] = CompletableFuture.runAsync(
                    () -> drawStrip(frame, canvas, top, bottom), GameThreads.drawing());
        }
        CompletableFuture.allOf(strips).join();
        prepared = canvas;
    }

    private void drawStrip(List<ScreenItem> frame, BufferedImage canvas, int top, int bottom) {
        Graphics2D graphics = canvas.createGraphics();
        try {
            graphics.clipRect(0, top, canvas.getWidth(), bottom - top);
            graphics.setColor(getBackground());
            graphics.fillRect(0, top, canvas.getWidth(), bottom - top);
            draw(frame, graphics);
        } finally {
            graphics.dispose();
        }
    }

    public void setFrame(List<ScreenItem> frame) {
        this.frame = frame;
        spare = picture;
        picture = prepared;
        prepared = null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (picture != null
                && picture.getWidth() == getWidth() && picture.getHeight() == getHeight()) {
            g.drawImage(picture, 0, 0, null);
            return;
        }
        super.paintComponent(g);
        draw(frame, g);
    }

    private boolean isAccelerated() {
        GraphicsConfiguration screen = getGraphicsConfiguration();
        return screen != null && screen.getImageCapabilities().isAccelerated();
    }

    private static void draw(List<ScreenItem> frame, Graphics g) {
        for (ScreenItem item : frame) {
            g.drawImage(
                    item.texture().getImage(),
                    item.x(),
                    item.y(),
                    item.width(),
                    item.height(),
                    null
            );
        }
    }
}
