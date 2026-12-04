package game.interactor.gameModel.systems.inventorysystem.items;

import game.interactor.gameModel.Sound;
import game.settings.GameSettings;

/** Holding nothing: attacking with bare hands. */
public final class Empty extends Weapon {

    public Empty() {
        super(Sound.PUNCH,
                GameSettings.PLAYER_ATTACK,
                GameSettings.PLAYER_ATTACK_RANGE,
                GameSettings.PLAYER_KNOCKBACK);
    }
}
