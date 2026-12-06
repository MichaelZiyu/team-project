package game.interactor.gameModel.items;

import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.core.GameSettings;

/** A red potion, which gives back hp and is used up. */
public final class Potion extends UsableItem {

    @Override
    public boolean useBy(Entity user) {
        if (!user.startAttack(getName())) {
            return false;
        }
        user.makeSound(Sound.POTION);
        user.getStats().heal(GameSettings.POTION_HEALING);
        return true;
    }
}
