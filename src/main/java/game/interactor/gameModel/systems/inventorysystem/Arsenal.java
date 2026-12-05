package game.interactor.gameModel.systems.inventorysystem;

import game.interactor.gameModel.items.weapons.WeaponKind;
import java.io.Serializable;
import java.util.EnumMap;
import java.util.Map;

/**
 * A player's weapons: a rack of each kind, the one chosen from each carried at hand, and which of
 * those two is in their hand.
 */
public final class Arsenal implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<WeaponKind, WeaponRack> racks = new EnumMap<>(WeaponKind.class);
    private WeaponKind inHand = WeaponKind.MELEE;

    public Arsenal() {
        for (WeaponKind kind : WeaponKind.values()) {
            racks.put(kind, new WeaponRack());
        }
    }

    /** Returns the rack of a kind of weapons. */
    public WeaponRack getRack(WeaponKind kind) {
        return racks.get(kind);
    }

    /**
     * Takes the weapon of a kind carried at hand in hand; with that kind in hand already, carries
     * the next of that kind instead, after the last the first.
     */
    public void takeUp(WeaponKind kind) {
        if (inHand == kind) {
            getRack(kind).chooseNext();
        }
        inHand = kind;
    }

    /**
     * Carries another weapon of a kind at hand, if there is one there, and takes the one of that
     * kind in hand either way.
     *
     * @param index which of the rack, from 0
     */
    public void takeUp(WeaponKind kind, int index) {
        getRack(kind).choose(index);
        inHand = kind;
    }

    /** Returns what is carried at hand, as everyone sees it. */
    public Wielding getWielding() {
        return new Wielding(
                nameOf(getRack(WeaponKind.RANGED)), nameOf(getRack(WeaponKind.MELEE)), inHand);
    }

    private static String nameOf(WeaponRack rack) {
        String chosen = rack.getChosen();
        return chosen == null ? InventorySystem.EMPTY_HANDS : chosen;
    }
}
