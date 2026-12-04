package game.interactor.gameModel.systems.inventorysystem;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Arrays;

/**
 * An entity's items, in the hotbar's slots, and which slot is selected. It knows items by their
 * names; {@link InventorySystem} has the items themselves.
 */
public class Inventory implements Serializable {
    private static final long serialVersionUID = 1L;

    /** How many slots the hotbar has. */
    public static final int HOTBAR_SIZE = 9;

    private int selectedSlot;

    private ItemStack[] slots = emptySlots();

    private static ItemStack[] emptySlots() {
        ItemStack[] slots = new ItemStack[HOTBAR_SIZE];
        Arrays.fill(slots, ItemStack.EMPTY);
        return slots;
    }

    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        if (slots == null) {
            // Saved before inventories held items.
            slots = emptySlots();
        }
    }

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

    /** Returns what is in a slot. */
    public ItemStack getStack(int slot) {
        return slots[slot];
    }

    /** Returns the name of the item in the selected slot. */
    public String getSelectedItem() {
        return slots[selectedSlot].item();
    }

    /** Puts items in a slot, in place of whatever was there. */
    public void put(int slot, String item, int count) {
        slots[slot] = count > 0 ? new ItemStack(item, count) : ItemStack.EMPTY;
    }

    /**
     * Adds items to the slot that has the same ones, or to the first empty slot.
     *
     * @return whether there was a slot for them
     */
    public boolean add(String item, int count) {
        for (int slot = 0; slot < HOTBAR_SIZE; slot++) {
            if (!slots[slot].isEmpty() && slots[slot].item().equals(item)) {
                put(slot, item, slots[slot].count() + count);
                return true;
            }
        }
        for (int slot = 0; slot < HOTBAR_SIZE; slot++) {
            if (slots[slot].isEmpty()) {
                put(slot, item, count);
                return true;
            }
        }
        return false;
    }

    /** Takes items out of a slot, or all of them if there are fewer. */
    public void remove(int slot, int count) {
        put(slot, slots[slot].item(), slots[slot].count() - count);
    }

    public boolean isEmpty() {
        return Arrays.stream(slots).allMatch(ItemStack::isEmpty);
    }
}
