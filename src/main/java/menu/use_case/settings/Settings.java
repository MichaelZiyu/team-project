package menu.use_case.settings;

import java.util.Objects;

/** An immutable snapshot of the configurable game settings. */
public final class Settings {
    private final FrameSize frame_size;
    private final boolean fullscreen;

    /** Creates windowed settings with the given window size. */
    public Settings(FrameSize frame_size) {
        this(frame_size, false);
    }

    /**
     * Creates settings.
     *
     * @param frame_size the window's size when it is not full screen
     * @param fullscreen whether the window fills the screen
     */
    public Settings(FrameSize frame_size, boolean fullscreen) {
        this.frame_size = Objects.requireNonNull(frame_size);
        this.fullscreen = fullscreen;
    }

    public FrameSize frameSize() {
        return frame_size;
    }

    /**
     * Returns whether the window fills the screen.
     *
     * @return true for full screen
     */
    public boolean fullscreen() {
        return fullscreen;
    }

    public Settings withFrameSize(FrameSize frame_size) {
        return new Settings(frame_size, fullscreen);
    }

    /**
     * Returns these settings, full screen or not.
     *
     * @param fullscreen whether the window fills the screen
     * @return the settings, otherwise the same
     */
    public Settings withFullscreen(boolean fullscreen) {
        return new Settings(frame_size, fullscreen);
    }

    public record FrameSize(int width, int height) {
        @Override
        public String toString() {
            return width + " × " + height;
        }
    }
}
