package game.interactor.gameModel.systems.inventorysystem;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.items.weapons.MoonLightSword;
import game.interactor.gameModel.items.weapons.Hammer;
import game.interactor.gameModel.items.weapons.ElectroBow;
import game.interactor.gameModel.items.Empty;
import game.interactor.gameModel.items.Item;
import game.interactor.gameModel.items.Potion;
import game.interactor.gameModel.items.weapons.Spear;
import game.interactor.gameModel.items.weapons.Staff;
import game.interactor.gameModel.items.weapons.Sword;
import game.interactor.gameModel.items.weapons.Weapon;
import game.interactor.gameModel.core.GameSettings;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Has every item of the game, by name. There is one of each, shared by everyone who holds it. To
 * add an item, list it here and give it a folder of images named after it.
 */
public final class InventorySystem {

    private static final Weapon NOTHING = new Empty();
    private static final Weapon SWORD = new Sword();
    private static final Weapon HAMMER = new Hammer();
    private static final Weapon STAFF = new Staff();
    private static final Weapon MOONLIGHT_SWORD = new MoonLightSword();
    private static final Weapon SPEAR = new Spear();
    private static final Weapon ELECTRO_BOW = new ElectroBow();
    private static final Item POTION = new Potion();

    /** The name of the item that stands for holding nothing. */
    public static final String EMPTY_HANDS = NOTHING.getName();

    private static final Map<String, Item> ITEMS =
            Stream.of(NOTHING, SWORD, HAMMER, STAFF, POTION, MOONLIGHT_SWORD, SPEAR, ELECTRO_BOW)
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

    /** Returns the weapon with a name, or bare hands if there is no such weapon. */
    public static Weapon getWeapon(String name) {
        return getItem(name) instanceof Weapon weapon ? weapon : NOTHING;
    }

    /** The weapons a player starts with, each kind in the order of its rack. */
    private static final List<Weapon> STARTING_WEAPONS =
            List.of(SWORD, HAMMER, MOONLIGHT_SWORD, SPEAR, STAFF, ELECTRO_BOW);

    /** Returns every weapon of the game, bare hands aside, each kind in the order of its rack. */
    public static List<Weapon> getWeapons() {
        return STARTING_WEAPONS;
    }

    /**
     * Gives a player what they start with: the starting weapons, which they keep, and starting
     * potions if their hotbar is empty. A save from before weapons were kept apart from the
     * hotbar has any other weapons moved to their racks after those, and the rest of its items
     * to the first slots.
     */
    public static void giveStartingItems(Inventory inventory, Arsenal arsenal) {
        for (Weapon weapon : STARTING_WEAPONS) {
            arsenal.getRack(weapon.getKind()).add(weapon.getName());
        }
        for (int slot = 0; slot < Inventory.HOTBAR_SIZE; slot++) {
            String item = inventory.getStack(slot).item();
            if (getItem(item) instanceof Weapon weapon && weapon != NOTHING) {
                arsenal.getRack(weapon.getKind()).add(item);
                inventory.put(slot, item, 0);
            }
        }
        inventory.pack();
        if (inventory.isEmpty()) {
            inventory.add(POTION.getName(), GameSettings.STARTING_POTIONS);
        }
    }

    /** Adds what a player is given for gaining levels: a potion for each. */
    public static void giveLevelItems(Inventory inventory, int levels) {
        inventory.add(POTION.getName(), levels);
    }
}
