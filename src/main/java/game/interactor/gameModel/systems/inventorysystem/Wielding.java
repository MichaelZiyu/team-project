package game.interactor.gameModel.systems.inventorysystem;

import game.interactor.gameModel.items.weapons.WeaponKind;

/**
 * What a player carries at hand, as everyone sees it: their ranged and melee weapons, by name,
 * and which of the two is in their hand.
 *
 * @param ranged the ranged weapon, or {@link InventorySystem#EMPTY_HANDS}
 * @param melee the melee weapon, or {@link InventorySystem#EMPTY_HANDS}
 * @param inHand which of them is in hand
 */
public record Wielding(String ranged, String melee, WeaponKind inHand) {

    /** Carrying nothing, with bare hands. */
    public static final Wielding BARE_HANDS =
            new Wielding(InventorySystem.EMPTY_HANDS, InventorySystem.EMPTY_HANDS, WeaponKind.MELEE);

    /** Returns the weapon of a kind. */
    public String of(WeaponKind kind) {
        return kind == WeaponKind.RANGED ? ranged : melee;
    }

    /** Returns the weapon in hand. */
    public String held() {
        return of(inHand);
    }
}
