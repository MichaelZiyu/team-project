package menu.use_case.settings;

import java.util.Objects;

/** An immutable snapshot of the configurable game settings. */
public final class Settings {
    private final FrameSize frame_size;

    public Settings(FrameSize frame_size) {
        this.frame_size = Objects.requireNonNull(frame_size);
    }

    public FrameSize frameSize() {
        return frame_size;
    }

    public Settings withFrameSize(FrameSize frame_size) {
        return new Settings(frame_size);
    }

    public record FrameSize(int width, int height) {
        @Override
        public String toString() {
            return width + " × " + height;
        }
    }
}
