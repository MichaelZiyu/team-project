package game.interactor.outputData.commands;

import game.interactor.gameModel.Skin;
import game.interactor.gameModel.core.Sound;

/**
 * A sound is heard around a place, even if whoever made it is gone by then.
 *
 * @param sound the sound
 * @param skin the skin of whoever made it
 * @param x the place, in world pixels
 * @param y the place, in world pixels
 */
public record SoundCommand(Sound sound, Skin skin, double x, double y) implements SystemCommand {

    @Override
    public String format() {
        return "sound," + sound + "," + x + "," + y
                + (skin == Skin.DEFAULT ? "" : "," + skin.getId());
    }

    @Override
    public SoundCommand rename(String from, String to) {
        return this;
    }
}
