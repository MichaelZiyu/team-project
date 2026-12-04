package game.interactor.outputData.commands;

import game.interactor.gameModel.Sound;

/**
 * A sound is heard around a place, even if whoever made it is gone by then.
 *
 * @param sound the sound
 * @param x the place, in world pixels
 * @param y the place, in world pixels
 */
public record SoundCommand(Sound sound, double x, double y) implements SystemCommand {

    @Override
    public String format() {
        return "sound," + sound + "," + x + "," + y;
    }

    @Override
    public SoundCommand rename(String from, String to) {
        return this;
    }
}
