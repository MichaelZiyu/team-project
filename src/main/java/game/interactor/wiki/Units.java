package game.interactor.wiki;

import game.interactor.gameModel.weather.Ground;
import game.interactor.gameModel.core.GameSettings;
import java.util.Locale;

/** Puts the game's figures, kept in pixels and ticks, in words a player understands. */
final class Units {

    private Units() {
    }

    /** A distance, such as "6.2 blocks". */
    static String blocks(double pixels) {
        return String.format(Locale.ROOT, "%.1f blocks", pixels / Ground.BLOCK_PX);
    }

    /** A length of time, such as "1.05 s". */
    static String seconds(double ticks) {
        return String.format(Locale.ROOT, "%.2f s", ticks / GameSettings.FPS);
    }

    /** A speed, such as "2.8 blocks/s". */
    static String blocksPerSecond(double pixelsPerTick) {
        return String.format(Locale.ROOT, "%.1f blocks/s",
                pixelsPerTick * GameSettings.FPS / Ground.BLOCK_PX);
    }

    /** An angle, such as "50 degrees". */
    static String degrees(double degrees) {
        return String.format(Locale.ROOT, "%.0f degrees", degrees);
    }

    /** A share, such as "50%". */
    static String percent(double share) {
        return String.format(Locale.ROOT, "%.0f%%", share * 100);
    }

    /** A number with one decimal, such as "4.6". */
    static String oneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
