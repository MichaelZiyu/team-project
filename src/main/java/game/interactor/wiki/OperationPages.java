package game.interactor.wiki;

import static game.interactor.wiki.Units.blocks;
import static game.interactor.wiki.Units.blocksPerSecond;
import static game.interactor.wiki.Units.percent;
import static game.interactor.wiki.Units.seconds;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.weather.Ground;
import game.interactor.wiki.WikiPage.Section;
import game.interactor.wiki.WikiPage.Stat;
import game.interactor.gameModel.core.GameSettings;
import java.util.List;

/**
 * The wiki's manual: a page for each thing a player does, the keys that do it and what comes of
 * it, its figures the game's own. Each page shows the player doing it, in the skin they wear.
 */
public final class OperationPages {

    /** How many times bigger than in the game the player is drawn. */
    private static final int PICTURE_SCALE = 2;
    /** How many times bigger than in the hotbar an item is drawn. */
    private static final int ITEM_SCALE = 4;

    private final LoadTextureBoundary loader;

    /**
     * Makes the pages from the game's images.
     *
     * @param loader loads the player's animations and the items' pictures
     */
    public OperationPages(LoadTextureBoundary loader) {
        this.loader = loader;
    }

    /**
     * Makes the manual's pages, in the order a new player needs them.
     *
     * @param skin the skin the player wears, shown doing each thing
     */
    public List<WikiPage> pages(Skin skin) {
        return List.of(moving(skin), jumping(skin), attacking(skin), switchingWeapons(skin),
                usingItems(), shield(skin), hammerBounce(skin), menu(skin));
    }

    /** Returns the player in one of the skin's animations, bigger than in the game. */
    private Texture player(Skin skin, String animation) {
        return loader.loadTexture(skin.getTexturePath() + "/" + animation,
                GameSettings.PLAYER_WIDTH * PICTURE_SCALE,
                GameSettings.PLAYER_HEIGHT * PICTURE_SCALE);
    }

    private static double walkingSpeed() {
        return GameSettings.PLAYER_WALKING_SPEED;
    }

    private WikiPage moving(Skin skin) {
        return new WikiPage("Moving", player(skin, "moveright"), List.of(
                new Stat("Walk", "W A S D"),
                new Stat("Run", "Hold Shift"),
                new Stat("Walking speed", blocksPerSecond(walkingSpeed())),
                new Stat("Running speed", blocksPerSecond(
                        walkingSpeed() * GameSettings.PLAYER_RUN_COEFFICIENT)),
                new Stat("In water", "-" + percent(GameSettings.IN_WATER_SLOWDOWN))), List.of(
                new Section("Walking",
                        "W walks up, S down, A left and D right. Hold two at once to walk "
                                + "diagonally. You face the way you walk."),
                new Section("Running",
                        "Hold Shift while walking to run, "
                                + GameSettings.PLAYER_RUN_COEFFICIENT
                                + " times as fast. While you charge a weapon, Shift has "
                                + "another use: see Attacking."),
                new Section("Aiming",
                        "The movement keys held when you attack aim it: any of eight ways, "
                                + "diagonals too. With none held, you attack the way you "
                                + "face."),
                new Section("Water",
                        "Wading in water slows you by "
                                + percent(GameSettings.IN_WATER_SLOWDOWN)
                                + " until you are out. Mobs never walk into water.")));
    }

    private WikiPage jumping(Skin skin) {
        return new WikiPage("Jumping", player(skin, "moveforward"), List.of(
                new Stat("Jump", "Space"),
                new Stat("Height", blocks(GameSettings.JUMP_HEIGHT)),
                new Stat("Ground step", blocks(Ground.STEP_PX))), List.of(
                new Section("How to jump",
                        "Press Space to jump " + blocks(GameSettings.JUMP_HEIGHT)
                                + " high. You can walk while you are in the air, but not jump "
                                + "again until you land."),
                new Section("Climbing",
                        "A jump takes you up onto ground one step ("
                                + blocks(Ground.STEP_PX) + ") higher. Higher ground needs a "
                                + "hammer's bounce: see Hammer Bounce."),
                new Section("In the air",
                        "Blows from the ground cannot reach you up there: only bullets hit "
                                + "you, and they pass over whoever is on the ground. You "
                                + "cannot use most weapons in the air; only the hammer "
                                + "strikes, smashing down as you fall.")));
    }

    private WikiPage attacking(Skin skin) {
        return new WikiPage("Attacking", player(skin, "attackright-sword"), List.of(
                new Stat("Attack", "J"),
                new Stat("Charge", "Hold J, let go"),
                new Stat("Keep a charge", "Z"),
                new Stat("Switch target", "Shift + W A S D")), List.of(
                new Section("Attacking",
                        "Press J to attack with the weapon in your hand, aimed with the "
                                + "movement keys. Each weapon then waits its attack interval "
                                + "before it can be used again: see its page under Weapons."),
                new Section("Charging",
                        "The staff, the fire spear, the electromagnetic bow, the moonlight "
                                + "sword and the hammer charge: hold J to charge, walking "
                                + "slowly meanwhile, and let go to release. Let go too early "
                                + "and the staff, spear and bow do nothing, while the "
                                + "moonlight sword slashes and the hammer smashes at once."),
                new Section("Targets",
                        "A charging staff, spear or bow locks onto the nearest enemy in range, "
                                + "flying ones first. Hold Shift and press a movement key to "
                                + "switch to the next enemy that way; you stand still "
                                + "meanwhile."),
                new Section("Keeping a charge",
                        "With the staff charged, press Z instead of letting go of J to keep "
                                + "the charge, and press Z again to let it go. See the "
                                + "staff's page.")));
    }

    private WikiPage switchingWeapons(Skin skin) {
        return new WikiPage("Switching Weapons", player(skin, "attackright-spear"), List.of(
                new Stat("Melee weapon", "E"),
                new Stat("Ranged weapon", "Q"),
                new Stat("Choose by number", "Hold Q or E + 1-9")), List.of(
                new Section("Two at hand",
                        "You carry one melee and one ranged weapon at hand, chosen from all "
                                + "the weapons you have of each kind, and hold one of them."),
                new Section("Taking one up",
                        "Press E to take your melee weapon in hand, Q your ranged one. Press "
                                + "the same key again with that kind already in hand to change "
                                + "to the next weapon of the kind, after the last the first."),
                new Section("Choosing by number",
                        "Hold Q or E and press a number key to take up that kind's weapon "
                                + "of that number: Q and 2 takes up your second ranged "
                                + "weapon."),
                new Section("Charges",
                        "Taking up another weapon never wastes a charge: the one you were "
                                + "charging keeps it, and when you take it up again and hold "
                                + "J, it goes on from where it was, or is ready at once if it "
                                + "was charged. So you can charge a weapon ahead and switch "
                                + "to it when the moment comes. "
                                + "The weapon kept at hand is what everyone else sees you "
                                + "carry.")));
    }

    private WikiPage usingItems() {
        int size = GameSettings.ITEM_SIZE * ITEM_SCALE;
        return new WikiPage("Using Items", loader.loadTexture("textures/items/potion", size,
                size), List.of(
                new Stat("Use an item", "1-9"),
                new Stat("Potion heals", GameSettings.POTION_HEALING + " hp"),
                new Stat("Potions to start", String.valueOf(GameSettings.STARTING_POTIONS))),
                List.of(
                new Section("The hotbar",
                        "The number keys 1 to 9 match the hotbar's slots, from the left. "
                                + "Press one to use the item in that slot at once, keeping "
                                + "your weapon in hand. An empty slot does nothing."),
                new Section("Potions",
                        "A potion gives back " + GameSettings.POTION_HEALING
                                + " hp and is used up. You start with "
                                + GameSettings.STARTING_POTIONS
                                + ", and each level you gain brings one more."),
                new Section("Not with Q or E",
                        "While Q or E is held, the number keys choose weapons instead: see "
                                + "Switching Weapons.")));
    }

    private WikiPage shield(Skin skin) {
        return new WikiPage("Shield and Parry", player(skin, "shieldright"), List.of(
                new Stat("Raise shield", "Hold K"),
                new Stat("Lower shield", "Let go of K"),
                new Stat("Parry window", seconds(GameSettings.PARRY_TICKS)),
                new Stat("Damage blocked", percent(1 - GameSettings.SHIELD_DAMAGE_SHARE))),
                List.of(
                new Section("Blocking",
                        "Hold K to raise your shield: you stand still behind it, and "
                                + percent(1 - GameSettings.SHIELD_DAMAGE_SHARE)
                                + " of each blow does not get through, nor does any status "
                                + "it would put on you. Let go of K to lower it."),
                new Section("Parrying",
                        "Raise it just before a blow or a bullet lands: for the first "
                                + seconds(GameSettings.PARRY_TICKS)
                                + " the shield turns it back. You take nothing, the attacker "
                                + "is stunned for " + seconds(GameSettings.STUN_TICKS)
                                + ", and you are invincible and purified for "
                                + seconds(GameSettings.PARRY_REWARD_TICKS) + "."),
                new Section("More",
                        "See the Shield page under Weapons for how long it can be held and "
                                + "its cooldown.")));
    }

    private WikiPage hammerBounce(Skin skin) {
        return new WikiPage("Hammer Bounce", player(skin, "attackright-hammer"), List.of(
                new Stat("Jump smash", "Space, then J"),
                new Stat("Smash damage", String.valueOf(GameSettings.HAMMER_JUMP_DAMAGE)),
                new Stat("Bounce height", blocks(GameSettings.HAMMER_BOUNCE_HEIGHT)),
                new Stat("Charge in the air", "Q, then hold J")), List.of(
                new Section("Jump smash",
                        "With the hammer in hand, press Space to jump and then J while in the "
                                + "air: you smash down for " + GameSettings.HAMMER_JUMP_DAMAGE
                                + " damage to everyone within "
                                + blocks(GameSettings.HAMMER_JUMP_SPLASH_RADIUS) + "."),
                new Section("Bounce",
                        "The smash throws you back up "
                                + blocks(GameSettings.HAMMER_BOUNCE_HEIGHT)
                                + ", high enough to land on ground "
                                + (int) (GameSettings.HAMMER_BOUNCE_HEIGHT / Ground.STEP_PX)
                                + " steps higher, where a jump does not reach. You cannot "
                                + "smash again until you land."),
                new Section("Charging in the air",
                        "While the bounce throws you up, press Q to take up your ranged "
                                + "weapon, then hold J to charge it, even cutting the smash "
                                + "short. You hang in the air as long as you charge, and you "
                                + "are invincible, golden light and all, until the charge is "
                                + "over. Let go of J to fire, then fall."),
                new Section("Charged smash",
                        "Charge the hammer in full on the ground first (hold J for "
                                + seconds(GameSettings.HAMMER_CHARGE_TICKS)
                                + "), and your next jump smash uses the charge up: "
                                + GameSettings.CHARGED_HAMMER_DAMAGE
                                + " damage, stunning everyone it hits for "
                                + seconds(GameSettings.CHARGED_HAMMER_STUN_TICKS) + "."),
                new Section("Why",
                        "It lifts you out of reach of every blow from the ground and makes "
                                + "you safe from bullets while you aim: the safest way to "
                                + "fire the staff or throw the spear into a crowd.")));
    }

    private WikiPage menu(Skin skin) {
        return new WikiPage("Menu", player(skin, "rest"), List.of(
                new Stat("Pause", "Esc or M"),
                new Stat("Back", "Esc or M")), List.of(
                new Section("The game menu",
                        "Press Esc or M to open the game menu, and again to close it. There "
                                + "you can change your skin, read this wiki, or save and "
                                + "quit."),
                new Section("The wiki",
                        "In the wiki, choose a category on the left, then an entry. Esc or M "
                                + "takes you back to the game menu."),
                new Section("Dying",
                        "When you die, choose Respawn to come back to life, or save and "
                                + "quit.")));
    }
}
