package game.interactor.gameModel.systems.inventorysystem;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Arrays;

/**
 * The items an entity keeps in the hotbar's slots, such as potions, used with the slots' keys.
 * It knows items by their names; {@link InventorySystem} has the items themselves. Weapons are
 * kept apart, in an {@link Arsenal}.
 */
public class Inventory implements Serializable {
    private static final long serialVersionUID = 1L;

    /** How many slots the hotbar has. */
    public static final int HOTBAR_SIZE = 9;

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

    /** Returns what is in a slot, or nothing for a slot outside the hotbar. */
    public ItemStack getStack(int slot) {
        return slot >= 0 && slot < HOTBAR_SIZE ? slots[slot] : ItemStack.EMPTY;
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

    /** Moves the items to the first slots, keeping their order. */
    public void pack() {
        ItemStack[] packed = Arrays.stream(slots)
                .filter(stack -> !stack.isEmpty())
                .toArray(ItemStack[]::new);
        slots = emptySlots();
        System.arraycopy(packed, 0, slots, 0, packed.length);
    }

    /** Returns whether any slot has an item. */
    public boolean contains(String item) {
        return Arrays.stream(slots).anyMatch(stack -> !stack.isEmpty() && stack.item().equals(item));
    }

    public boolean isEmpty() {
        return Arrays.stream(slots).allMatch(ItemStack::isEmpty);
    }
}
