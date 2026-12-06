package game.interactor.gameModel.items;

import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.items.weapons.MeleeWeapon;
import game.interactor.gameModel.core.GameSettings;

/** Holding nothing: attacking with bare hands. */
public final class Empty extends MeleeWeapon {

    public Empty() {
        super(Sound.PUNCH,
                GameSettings.PLAYER_ATTACK,
                GameSettings.PLAYER_ATTACK_RANGE,
                GameSettings.PLAYER_KNOCKBACK,
                GameSettings.BARE_HANDS_ATTACK_INTERVAL);
    }
}
