package game.interactor.wiki;

import game.interactor.gameModel.core.Texture;
import java.util.List;

/**
 * A page of the in-game wiki, about a weapon or a mob: its picture, a panel of figures, and what
 * a player needs to know about it, all taken from the game's own settings.
 *
 * @param title what it is called
 * @param picture how it looks, played over and over if it moves; a copy of its own
 * @param stats the figures shown in its panel, in order
 * @param sections what is said about it, in order
 */
public record WikiPage(String title, Texture picture, List<Stat> stats, List<Section> sections) {

    /**
     * A figure in a page's panel.
     *
     * @param label what it is, such as "Damage"
     * @param value how much, in words a player understands, such as "6.2 blocks"
     */
    public record Stat(String label, String value) {
    }

    /**
     * A part of what a page says.
     *
     * @param heading its heading
     * @param text what it says
     */
    public record Section(String heading, String text) {
    }
}
