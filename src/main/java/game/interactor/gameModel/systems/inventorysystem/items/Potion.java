package game.interactor.gameModel.systems.inventorysystem.items;

import game.interactor.gameModel.Sound;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.systems.inventorysystem.Inventory;
import game.settings.GameSettings;

/** A red potion, which gives back hp and is used up. */
public final class Potion extends Item {

    @Override
    public void use(Entity user) {
        if (user.startAttack(getName())) {
            user.makeSound(Sound.POTION);
            user.getStats().heal(GameSettings.POTION_HEALING);
            Inventory inventory = user.getInventory();
            inventory.remove(inventory.getSelectedSlot(), 1);
        }
    }
}
