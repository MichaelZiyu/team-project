package game.interactor;

import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.items.weapons.WeaponKind;
import game.interactor.inputData.PlayerCommand.WeaponKeyCommandType;

/**
 * Reads the keys that choose items: Q takes up the ranged weapon and E the melee one, or the next
 * of that kind if it is in hand already; with one of them held, a number key takes up that kind's
 * weapon of its number instead, and otherwise it uses the item in its hotbar slot. It only
 * remembers which weapon key is held.
 */
final class ItemKeys {

    /** The kind whose weapon key is held, the last pressed; or null for neither. */
    private WeaponKind held;

    /** Takes up a kind's weapon as its key is pressed, or forgets the key as it is let go of. */
    void weaponKey(WeaponKeyCommandType key, Player player) {
        WeaponKind kind = key.ranged() ? WeaponKind.RANGED : WeaponKind.MELEE;
        if (key.pressed()) {
            held = kind;
            player.takeUp(kind);
        } else if (held == kind) {
            held = null;
        }
    }

    /**
     * Takes up the held weapon key's weapon of a number, if there is one, or else uses the item
     * in the hotbar slot of that number.
     *
     * @param number from 0 (the first)
     */
    void numberKey(int number, Player player) {
        if (held != null) {
            player.takeUp(held, number);
        } else {
            player.useSlot(number);
        }
    }
}
