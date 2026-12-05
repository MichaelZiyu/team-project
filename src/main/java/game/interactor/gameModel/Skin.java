package game.interactor.gameModel;

import java.util.Locale;

/**
 * The looks a player can choose from. To add one, list it here and give it a folder named after it
 * among the player's textures, {@code textures/player/gpt} for {@code GPT}, with every animation
 * the default one has, each as long as there. Its sounds are in {@code sounds/actions/gpt}.
 */
public enum Skin {
    DEFAULT,
    GPT,
    CLAUDE;

    /** Returns what the skin is called in the game's files, and what other computers are told. */
    public String getId() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Returns the folder of the skin's animations. */
    public String getTexturePath() {
        return "textures/player/" + getId();
    }

    /** Returns the skin with an ID, or the default one if there is none, as in a newer version. */
    public static Skin of(String id) {
        for (Skin skin : values()) {
            if (skin.getId().equals(id)) {
                return skin;
            }
        }
        return DEFAULT;
    }
}
