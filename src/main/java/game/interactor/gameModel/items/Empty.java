package game.interactor.gamemodel.items;

import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.items.weapons.MeleeWeapon;
import game.settings.GameSettings;

/** Holding nothing: attacking with bare hands. */
public final class Empty extends MeleeWeapon {

  /** Creates bare hands, which punch. */
  public Empty() {
    super(Sound.PUNCH,
        GameSettings.PLAYER_ATTACK,
        GameSettings.PLAYER_ATTACK_RANGE,
        GameSettings.PLAYER_KNOCKBACK,
        GameSettings.BARE_HANDS_ATTACK_INTERVAL);
  }
}
