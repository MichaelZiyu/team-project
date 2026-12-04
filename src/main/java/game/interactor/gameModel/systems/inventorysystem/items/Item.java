package game.interactor.gameModel.systems.inventorysystem.items;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entities.Entity;
import game.settings.GameSettings;

import java.util.Locale;

/**
 * A kind of thing an entity can hold and use. Everyone holding one shares the same object, so it
 * keeps anything that differs between its users by user.
 */
public abstract class Item {

    private Texture texture;

    /** Returns the item's name, which its texture folder and animations are named after. */
    public final String getName() {
        return getClass().getSimpleName().toLowerCase(Locale.ROOT);
    }

    /** Loads the item's images. An item that needs more than its picture loads them here too. */
    public void loadTexture(LoadTextureBoundary loader) {
        texture = loader.loadTexture(
                getTexturePath(), GameSettings.ITEM_SIZE, GameSettings.ITEM_SIZE);
    }

    protected final String getTexturePath() {
        return "textures/items/" + getName();
    }

    /** Moves the item's animation on. Does nothing before its images are loaded. */
    public void tick() {
        if (texture != null) {
            texture.tick();
        }
    }

    /** Returns the item's picture, as it looks in its user's possession. */
    public Texture getTexture(Entity user) {
        return texture;
    }

    /** Uses the item, as its user presses the key for it. */
    public abstract void use(Entity user);

    /** Reacts to its user letting go of the key. Most items do nothing. */
    public void release(Entity user) {
    }

    /** Reacts to its user pressing the key that changes items. Most items do nothing. */
    public void transform(Entity user) {
    }

    /** Returns whether holding the key down uses the item again and again. */
    public boolean isUsedRepeatedly() {
        return false;
    }
}
