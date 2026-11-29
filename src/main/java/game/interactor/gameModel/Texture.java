package game.interactor.gameModel;

import javax.swing.*;
import java.awt.image.BufferedImage;

/** Image reference and drawing dimensions in pixels. The image is shared without copying. */
public class Texture {

    private BufferedImage image;
    private int width, height;

    /** Stores the image reference and drawing dimensions without validation or copying. */
    public Texture(BufferedImage image, int width, int height) {
        this.image = image;
        this.width = width;
        this.height = height;
    }
    
    /** Returns the shared image used by the panel when drawing. */
    public BufferedImage getImage() {
        return image;
    }

    /** Animation extension point. Currently leaves the image unchanged. */
    public void tick() {

    }
    
    /** Returns the drawing width in pixels. */
    public int getWidth() {
        return width;
    }
    
    /** Returns the drawing height in pixels. */
    public int getHeight() {
        return height;
    }
}
