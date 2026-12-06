package game.interactor.gameModel.items;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.core.GameSettings;

import java.util.Locale;

/**
 * A kind of thing an entity can have: a {@link game.interactor.gameModel.items.weapons.Weapon} to
 * hold and attack with, or a {@link UsableItem} kept in the hotbar. Everyone having one shares
 * the same object, so it keeps anything that differs between its users by user.
 */
public abstract class Item {

    private Texture texture;

    /** Its picture floating beside its user, if bigger than in the hotbar; null if not. */
    private Texture floating;

    /** Returns the item's name, which its texture folder and animations are named after. */
    public final String getName() {
        return getClass().getSimpleName().toLowerCase(Locale.ROOT);
    }

    /** Loads the item's images. An item that needs more than its picture loads them here too. */
    public void loadTexture(LoadTextureBoundary loader) {
        texture = loader.loadTexture(
                getTexturePath(), GameSettings.ITEM_SIZE, GameSettings.ITEM_SIZE);
        int size = (int) Math.round(GameSettings.ITEM_SIZE * getFloatingScale());
        floating = size == GameSettings.ITEM_SIZE
                ? null : loader.loadTexture(getTexturePath(), size, size);
    }

    /** Returns how many times bigger than in the hotbar it is seen floating beside its user. */
    protected double getFloatingScale() {
        return 1;
    }

    /** Returns the folder of the item's picture. */
    public final String getTexturePath() {
        return "textures/items/" + getName();
    }

    /** Moves the item's animation on. Does nothing before its images are loaded. */
    public void tick() {
        if (texture != null) {
            texture.tick();
        }
        if (floating != null) {
            floating.tick();
        }
    }

    /** Returns the item's picture, as it looks in its user's possession. */
    public Texture getTexture(Entity user) {
        return texture;
    }

    /** Returns the item's picture floating beside its user: bigger, for a big item. */
    public Texture getFloatingTexture(Entity user) {
        return floating != null ? floating : getTexture(user);
    }
}
