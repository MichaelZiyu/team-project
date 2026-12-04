package game.interactor.gameModel;

import java.io.Serializable;

/**
 * An entity's inventory. For now it holds which of the hotbar's slots is selected; the items in
 * the slots come later.
 */
public class Inventory implements Serializable {
    private static final long serialVersionUID = 1L;

    /** How many slots the hotbar has. */
    public static final int HOTBAR_SIZE = 9;

    private int selectedSlot;

    /**
     * Returns the selected hotbar slot.
     *
     * @return the slot, from 0 (leftmost) to {@code HOTBAR_SIZE - 1}
     */
    public int getSelectedSlot() {
        return selectedSlot;
    }

    /**
     * Selects a hotbar slot. A slot outside the hotbar is ignored.
     *
     * @param slot the slot, from 0 (leftmost) to {@code HOTBAR_SIZE - 1}
     */
    public void selectSlot(int slot) {
        if (slot >= 0 && slot < HOTBAR_SIZE) {
            selectedSlot = slot;
        }
    }
}
