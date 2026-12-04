package game.interactor.gameModel.systems.inventorysystem.items;

import game.settings.GameSettings;

/** A one-handed sword, which reaches further and hits harder than bare hands. */
public final class Sword extends Weapon {

    public Sword() {
        super(GameSettings.SWORD_DAMAGE, GameSettings.SWORD_RANGE, GameSettings.SWORD_KNOCKBACK);
    }
}
