package game.interactor.gameModel.items;

import game.interactor.gameModel.entities.Entity;

/**
 * An item kept in the hotbar and used straight from there with its slot's key, such as a potion;
 * it does not change the weapon in hand.
 */
public abstract class UsableItem extends Item {

    /**
     * Uses one, if its user can now.
     *
     * @return whether it was used up, so that there is one fewer
     */
    public abstract boolean useBy(Entity user);
}
