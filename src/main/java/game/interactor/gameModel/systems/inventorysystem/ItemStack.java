package game.interactor.gameModel.systems.inventorysystem;

import java.io.Serializable;

/**
 * A number of the same item, in one slot.
 *
 * @param item the item's name
 * @param count how many there are
 */
public record ItemStack(String item, int count) implements Serializable {
    private static final long serialVersionUID = 1L;

    /** What an empty slot holds: none of the bare hands' item. */
    static final ItemStack EMPTY = new ItemStack(InventorySystem.EMPTY_HANDS, 0);

    public boolean isEmpty() {
        return count == 0;
    }
}
