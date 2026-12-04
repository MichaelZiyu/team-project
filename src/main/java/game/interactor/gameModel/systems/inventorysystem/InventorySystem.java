package game.interactor.gameModel.systems.inventorysystem;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.systems.inventorysystem.items.Empty;
import game.interactor.gameModel.systems.inventorysystem.items.Hammer;
import game.interactor.gameModel.systems.inventorysystem.items.Item;
import game.interactor.gameModel.systems.inventorysystem.items.Potion;
import game.interactor.gameModel.systems.inventorysystem.items.Staff;
import game.interactor.gameModel.systems.inventorysystem.items.Sword;
import game.settings.GameSettings;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Has every item of the game, by name. There is one of each, shared by everyone who holds it. To
 * add an item, list it here and give it a folder of images named after it.
 */
public final class InventorySystem {

    private static final Item NOTHING = new Empty();
    private static final Item SWORD = new Sword();
    private static final Item HAMMER = new Hammer();
    private static final Item STAFF = new Staff();
    private static final Item POTION = new Potion();

    /** The name of the item that stands for holding nothing. */
    public static final String EMPTY_HANDS = NOTHING.getName();

    private static final Map<String, Item> ITEMS =
            Stream.of(NOTHING, SWORD, HAMMER, STAFF, POTION)
                    .collect(Collectors.toUnmodifiableMap(Item::getName, Function.identity()));

    private InventorySystem() {
    }

    /** Loads every item's images. */
    public static void loadTexture(LoadTextureBoundary loader) {
        ITEMS.values().forEach(item -> item.loadTexture(loader));
    }

    /** Moves every item's animation on. */
    public static void tick() {
        ITEMS.values().forEach(Item::tick);
    }

    /** Returns the item with a name, or bare hands if there is none. */
    public static Item getItem(String name) {
        return ITEMS.getOrDefault(name, NOTHING);
    }

    /** Fills an inventory with what a player starts with, unless there is something in it. */
    public static void giveStartingItems(Inventory inventory) {
        if (inventory.isEmpty()) {
            inventory.add(SWORD.getName(), 1);
            inventory.add(HAMMER.getName(), 1);
            inventory.add(STAFF.getName(), 1);
            inventory.add(POTION.getName(), GameSettings.STARTING_POTIONS);
        }
    }

    /** Adds what a player is given for gaining levels: a potion for each. */
    public static void giveLevelItems(Inventory inventory, int levels) {
        inventory.add(POTION.getName(), levels);
    }
}
