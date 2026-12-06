package game.interactor.wiki;

import static game.interactor.wiki.Units.blocks;
import static game.interactor.wiki.Units.blocksPerSecond;
import static game.interactor.wiki.Units.degrees;
import static game.interactor.wiki.Units.oneDecimal;
import static game.interactor.wiki.Units.percent;
import static game.interactor.wiki.Units.seconds;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.core.Texture;
import game.interactor.gameModel.items.weapons.ChargedWeapon;
import game.interactor.gameModel.items.weapons.ElectroBow;
import game.interactor.gameModel.items.weapons.Hammer;
import game.interactor.gameModel.items.weapons.MoonLightSword;
import game.interactor.gameModel.items.weapons.Spear;
import game.interactor.gameModel.items.weapons.Staff;
import game.interactor.gameModel.items.weapons.Sword;
import game.interactor.gameModel.items.weapons.Weapon;
import game.interactor.gameModel.items.weapons.WeaponKind;
import game.interactor.gameModel.systems.inventorysystem.InventorySystem;
import game.interactor.gameModel.weather.Ground;
import game.interactor.wiki.WikiPage.Section;
import game.interactor.wiki.WikiPage.Stat;
import game.interactor.gameModel.core.GameSettings;
import java.util.List;
import java.util.stream.Stream;

/**
 * The wiki's pages about weapons, one for each, then one about the shield every player carries,
 * with their figures as the game has them. How long an attack takes depends on the animations of
 * the skin the player wears.
 */
public final class WeaponPages {

    /** How many times bigger than in the hotbar a weapon's picture is drawn. */
    private static final int PICTURE_SCALE = 4;
    /** How many times bigger than in the game the player holding up the shield is drawn. */
    private static final int SHIELD_PICTURE_SCALE = 2;

    private final LoadTextureBoundary loader;

    /**
     * Makes the pages from the game's images.
     *
     * @param loader loads the weapons' pictures and the player's animations
     */
    public WeaponPages(LoadTextureBoundary loader) {
        this.loader = loader;
    }

    /**
     * Makes a page about every weapon, and one about the shield.
     *
     * @param skin the skin the player wears, whose animations set how long attacks take
     * @return the weapons' pages, in the order of the weapon racks, then the shield's
     */
    public List<WikiPage> pages(Skin skin) {
        return Stream.concat(
                InventorySystem.getWeapons().stream().map(weapon -> page(weapon, skin)),
                Stream.of(shieldPage(skin))).toList();
    }

    /**
     * Makes the page about the shield, which every player carries besides their weapons: how to
     * block with it and how to parry.
     *
     * @param skin the skin the player wears, shown holding the shield up
     */
    WikiPage shieldPage(Skin skin) {
        List<Stat> stats = List.of(
                new Stat("Type", "Shield"),
                new Stat("Key", "Hold K"),
                new Stat("Parry window", seconds(GameSettings.PARRY_TICKS)),
                new Stat("Damage blocked", percent(1 - GameSettings.SHIELD_DAMAGE_SHARE)),
                new Stat("Hold time", seconds(GameSettings.SHIELD_TICKS)),
                new Stat("Cooldown", seconds(GameSettings.SHIELD_COOLDOWN)),
                new Stat("Attacker stunned", seconds(GameSettings.STUN_TICKS)),
                new Stat("Parry reward", seconds(GameSettings.PARRY_REWARD_TICKS)));
        List<Section> sections = List.of(
                new Section("How to use",
                        "Hold K to raise the shield and let go to lower it. You can raise it "
                                + "at any time, even in the middle of an attack, which it "
                                + "ends. While it is up you stand still: you cannot walk "
                                + "or jump."),
                new Section("Parry",
                        "For the first " + seconds(GameSettings.PARRY_TICKS)
                                + " after you raise it, the shield turns every attack back: "
                                + "you take no damage, and whoever made the attack, even "
                                + "with a bullet, is stunned for "
                                + seconds(GameSettings.STUN_TICKS)
                                + ". So press K just before a blow or a bullet lands."),
                new Section("Parry reward",
                        "A parry makes you invincible and purified for "
                                + seconds(GameSettings.PARRY_REWARD_TICKS)
                                + ": nothing hurts you, and harmful statuses such as being "
                                + "stunned, bound or set on fire are taken away and kept "
                                + "off. The shield comes down at once, ready to raise again "
                                + "with no cooldown, to parry the next blow."),
                new Section("Blocking",
                        "After the parry window, the raised shield only blocks: "
                                + percent(1 - GameSettings.SHIELD_DAMAGE_SHARE)
                                + " of the damage does not get through, and the blow puts "
                                + "no status on you. You can hold it up for "
                                + seconds(GameSettings.SHIELD_TICKS)
                                + " more, then it gets too heavy and comes down."),
                new Section("Cooldown",
                        "Once it comes down without a parry, whether you let go of K or "
                                + "held it too long, it cannot be raised again for "
                                + seconds(GameSettings.SHIELD_COOLDOWN) + "."),
                new Section("Limits",
                        "You cannot raise the shield, nor parry with it, while you are "
                                + "bound, set on fire, or stunned."));
        Texture picture = loader.loadTexture(skin.getTexturePath() + "/shielddown",
                GameSettings.PLAYER_WIDTH * SHIELD_PICTURE_SCALE,
                GameSettings.PLAYER_HEIGHT * SHIELD_PICTURE_SCALE);
        return new WikiPage("Shield", picture, stats, sections);
    }

    /** Makes a weapon's page. */
    WikiPage page(Weapon weapon, Skin skin) {
        Profile profile = profileOf(weapon);
        int size = GameSettings.ITEM_SIZE * PICTURE_SCALE;
        List<Stat> stats = List.of(
                new Stat("Type", weapon.getKind() == WeaponKind.MELEE ? "Melee" : "Ranged"),
                new Stat("Attack", profile.style()),
                new Stat("Damage type", weapon.getDamageType() == DamageType.MAGIC
                        ? "Magic" : "Physical"),
                new Stat("Damage", String.valueOf(profile.damage())),
                new Stat("Range", blocks(profile.range())),
                new Stat("Knockback", blocks(profile.knockback())),
                new Stat("Attack interval", seconds(weapon.getAttackInterval())),
                new Stat("DPS (one target)", oneDecimal(damagePerSecond(weapon, skin))));
        return new WikiPage(profile.title(), loader.loadTexture(weapon.getTexturePath(), size, size),
                stats, profile.sections());
    }

    /**
     * Returns how many ticks one usual attack on one enemy takes, from the moment the attack key
     * is pressed until the weapon can be used again: charging it, if it is charged, its attack's
     * animation, and its attack interval. A bullet's flight is left out, as if it hit at once.
     */
    int cycleTicks(Weapon weapon, Skin skin) {
        int charge = weapon instanceof ChargedWeapon charged ? charged.getChargeTicks() : 0;
        return charge + attackTicks(weapon, skin) + weapon.getAttackInterval();
    }

    /** Returns how much damage the usual attack does to one enemy every second, at most. */
    double damagePerSecond(Weapon weapon, Skin skin) {
        return profileOf(weapon).damage() * (double) GameSettings.FPS
                / Math.max(1, cycleTicks(weapon, skin));
    }

    /** Returns how many ticks the animation of the weapon's usual attack lasts. */
    private int attackTicks(Weapon weapon, Skin skin) {
        return loader.loadTexture(
                skin.getTexturePath() + "/attackdown-" + weapon.getAttackAnimation(),
                GameSettings.PLAYER_WIDTH, GameSettings.PLAYER_HEIGHT).getDurationTicks();
    }

    /**
     * What a page says about a weapon beyond its own figures.
     *
     * @param damage the damage of its usual attack
     * @param range how far its usual attack reaches, in pixels
     * @param knockback how far its usual attack knocks back, in pixels
     */
    private record Profile(String title, String style, int damage, double range,
            double knockback, List<Section> sections) {
    }

    private Profile profileOf(Weapon weapon) {
        return switch (weapon) {
            case Sword sword -> sword(sword);
            case Hammer hammer -> hammer(hammer);
            case MoonLightSword moonlight -> moonlightSword(moonlight);
            case Staff staff -> staff(staff);
            case Spear spear -> spear(spear);
            case ElectroBow bow -> electroBow(bow);
            default -> new Profile(weapon.getName(), "Single target", weapon.getDamage(),
                    weapon.getRange(), weapon.getKnockback(), List.of());
        };
    }

    private static Profile sword(Sword sword) {
        return new Profile("Sword", "Single target", sword.getDamage(), sword.getRange(),
                sword.getKnockback(), List.of(
                new Section("How to use",
                        "Press J to slash. The slash covers a fan reaching "
                                + blocks(sword.getRange()) + " from you, "
                                + degrees(GameSettings.SWORD_SPREAD_DEGREES)
                                + " to each side of the way you aim. Hold a movement "
                                + "key to aim any of eight ways, diagonals too; otherwise it "
                                + "slashes the way you face."),
                new Section("Single target",
                        "It hits only the nearest enemy in the fan, for "
                                + sword.getDamage() + " damage, and knocks them back "
                                + blocks(sword.getKnockback()) + "."),
                new Section("Cutting bullets",
                        "If an enemy bullet is flying in the fan, the slash strikes it down "
                                + "instead, so you can cut a web or a dark bolt out of the "
                                + "air."),
                new Section("Limits",
                        "A melee weapon: it cannot be used in the air.")));
    }

    private static Profile hammer(Hammer hammer) {
        double reach = hammer.getRange();
        return new Profile("Hammer", "Area · Chargeable", hammer.getDamage(),
                reach + GameSettings.HAMMER_SPLASH_RADIUS, hammer.getKnockback(), List.of(
                new Section("How to use",
                        "An old stone hammer, cracked all over. Press and let go of J to "
                                + "smash the ground " + blocks(reach)
                                + " ahead of you. Everyone within "
                                + blocks(GameSettings.HAMMER_SPLASH_RADIUS)
                                + " of where it lands takes " + hammer.getDamage()
                                + " damage, is knocked back " + blocks(hammer.getKnockback())
                                + " and thrown up into the air."),
                new Section("Charging",
                        "Hold J on the ground to charge it, walking at "
                                + percent(GameSettings.HAMMER_CHARGE_WALKING_SHARE)
                                + " of your speed: gold runs from the grip up the handle and "
                                + "into the cracks of its head. Let go before it is full and "
                                + "it smashes as usual. After "
                                + seconds(GameSettings.HAMMER_CHARGE_TICKS)
                                + " its cracks are filled with gold, and it keeps the charge, "
                                + "even when you take up another weapon, until your next "
                                + "jump smash."),
                new Section("Charged jump smash",
                        "A jump smash with the hammer charged uses up the charge: it does "
                                + GameSettings.CHARGED_HAMMER_DAMAGE + " damage, three times "
                                + "a jump smash's, to everyone within "
                                + blocks(GameSettings.HAMMER_JUMP_SPLASH_RADIUS)
                                + ", and stuns each of them for "
                                + seconds(GameSettings.CHARGED_HAMMER_STUN_TICKS) + "."),
                new Section("Jump smash",
                        "Jump (Space), then press J in the air to smash down harder: "
                                + GameSettings.HAMMER_JUMP_DAMAGE + " damage to everyone within "
                                + blocks(GameSettings.HAMMER_JUMP_SPLASH_RADIUS)
                                + ". The blow throws you back up "
                                + blocks(GameSettings.HAMMER_BOUNCE_HEIGHT)
                                + " over the ground, high enough to land on ground "
                                + (int) (GameSettings.HAMMER_BOUNCE_HEIGHT / Ground.STEP_PX)
                                + " levels higher, where a jump does not reach. You cannot "
                                + "smash again until you land."),
                new Section("Bounce and shoot",
                        "While you are thrown up by the hammer, you can take up a ranged "
                                + "weapon (Q) and charge it at once, even cutting the smash "
                                + "short. You hang in the air while you charge it, and nothing "
                                + "can hurt you until the charge is over.")));
    }

    private static Profile moonlightSword(MoonLightSword sword) {
        return new Profile("Moonlight Sword", "Area · Chargeable", sword.getDamage(),
                sword.getRange(), sword.getKnockback(), List.of(
                new Section("How to use",
                        "Every press of J starts charging it, and you walk at "
                                + percent(GameSettings.MOONLIGHT_SWORD_CHARGE_WALKING_SHARE)
                                + " of your speed meanwhile. Let go before it is charged and "
                                + "it slashes at once: a magic fan reaching "
                                + blocks(sword.getRange()) + ", "
                                + degrees(GameSettings.MOONLIGHT_SWORD_SPREAD_DEGREES)
                                + " to each side, aimed with the movement keys like "
                                + "the sword."),
                new Section("Hits everyone",
                        "Unlike the sword, the slash hits every enemy in the fan, "
                                + sword.getDamage() + " magic damage each, knocking them back "
                                + blocks(sword.getKnockback())
                                + ", and strikes down every enemy bullet in it."),
                new Section("Charged slash",
                        "Hold J for " + seconds(GameSettings.MOONLIGHT_SWORD_CHARGE_TICKS)
                                + " until the blade flashes, then let go: the slash reaches "
                                + blocks(GameSettings.MOONLIGHT_SWORD_CHARGED_RANGE)
                                + " and sends out a wave of moonlight. The wave flies "
                                + blocksPerSecond(GameSettings.SWORD_WAVE_SPEED) + " for "
                                + blocks(GameSettings.SWORD_WAVE_RANGE)
                                + " through everyone it touches, doing "
                                + GameSettings.SWORD_WAVE_DAMAGE + " magic damage, knocking "
                                + "them back " + blocks(GameSettings.SWORD_WAVE_KNOCKBACK)
                                + " and stunning them for "
                                + seconds(GameSettings.SWORD_WAVE_STUN_TICKS)
                                + ". It strikes down enemy bullets on its way."),
                new Section("Limits",
                        "After a slash you wait "
                                + seconds(GameSettings.MOONLIGHT_SWORD_ATTACK_INTERVAL)
                                + " before charging it again. Heavy, it cannot be used in the "
                                + "air.")));
    }

    private static Profile staff(Staff staff) {
        return new Profile("Staff", "Charged · Area", GameSettings.ARCANE_PULSE_DAMAGE,
                GameSettings.STAFF_LOCK_RANGE, GameSettings.ARCANE_PULSE_KNOCKBACK, List.of(
                new Section("How to use",
                        "Hold J to charge it for " + seconds(staff.getChargeTicks())
                                + ", walking at "
                                + percent(GameSettings.STAFF_CHARGE_WALKING_SHARE)
                                + " of your speed, then let go to fire. Let go earlier and "
                                + "nothing happens."),
                new Section("Aiming",
                        "While you charge it, it locks onto the nearest enemy within "
                                + blocks(GameSettings.STAFF_LOCK_RANGE)
                                + ", flying enemies first. Hold Shift and press a movement "
                                + "key to switch to the next enemy that way. With no enemy "
                                + "in range, it fires the way you aim with the movement "
                                + "keys."),
                new Section("Arcane pulse",
                        "The pulse flies " + blocksPerSecond(GameSettings.ARCANE_PULSE_SPEED)
                                + ", turning after its target, for up to "
                                + blocks(GameSettings.ARCANE_PULSE_RANGE)
                                + ". When it hits, it explodes: everyone within "
                                + blocks(GameSettings.ARCANE_PULSE_RADIUS) + " takes "
                                + GameSettings.ARCANE_PULSE_DAMAGE
                                + " magic damage and is knocked back "
                                + blocks(GameSettings.ARCANE_PULSE_KNOCKBACK) + "."),
                new Section("Kept charge",
                        "Once it is charged, press Z instead of letting go to keep the "
                                + "charge: the crystal glows. Then each press of J strikes "
                                + "those within " + blocks(staff.getRange())
                                + " of you with a burst of "
                                + GameSettings.ARCANE_BURST_DAMAGE
                                + " magic damage, twice the pulse's, which uses the charge up "
                                + "if it hits anyone. Press Z again to let the kept charge "
                                + "go."),
                new Section("In the air",
                        "A ranged weapon: usable in the air only while a hammer's smash "
                                + "throws you up. Charging it there, you hang in the air and "
                                + "nothing can hurt you until the charge is over.")));
    }

    private static Profile electroBow(ElectroBow bow) {
        return new Profile("Electromagnetic Bow", "Charged · Area", bow.getDamage(),
                bow.getRange(), bow.getKnockback(), List.of(
                new Section("How to use",
                        "A cyberpunk bow of neon and gunmetal. Hold J for "
                                + seconds(bow.getChargeTicks()) + " to draw it, walking at "
                                + percent(GameSettings.ELECTRO_BOW_CHARGE_WALKING_SHARE)
                                + " of your speed, then let go to shoot. It aims like the "
                                + "staff, at the nearest enemy within "
                                + blocks(GameSettings.ELECTRO_BOW_LOCK_RANGE)
                                + ", flying ones first; Shift and a movement key switch to "
                                + "the next. Let go earlier and nothing happens."),
                new Section("Electromagnetic arrow",
                        "The arrow flies "
                                + blocksPerSecond(GameSettings.ELECTRO_ARROW_SPEED)
                                + " straight on. The first it hits takes "
                                + GameSettings.ELECTRO_ARROW_DAMAGE + " damage and is knocked "
                                + "back " + blocks(GameSettings.ELECTRO_ARROW_KNOCKBACK)
                                + ", and the arrow sticks in them, going wherever they go. "
                                + "Hitting no one, it sticks in the ground "
                                + blocks(GameSettings.ELECTRO_ARROW_RANGE) + " away."),
                new Section("Electromagnetic blast",
                        "Stuck in someone or in the ground, the arrow bursts "
                                + seconds(GameSettings.ELECTRO_ARROW_FUSE_TICKS)
                                + " later: everyone within "
                                + blocks(GameSettings.ELECTRO_BLAST_RADIUS) + " takes "
                                + GameSettings.ELECTRO_BLAST_DAMAGE + " damage and is shocked "
                                + "for " + seconds(GameSettings.SHOCK_TICKS) + ", moving "
                                + percent(GameSettings.SHOCK_SLOWDOWN) + " slower, with "
                                + "sparks crackling over them. The blast knocks no one "
                                + "away."),
                new Section("Recoil",
                        "Each shot kicks you back "
                                + blocks(GameSettings.ELECTRO_BOW_RECOIL)
                                + ", the other way from where it flies, and throws you up "
                                + blocks(GameSettings.ELECTRO_BOW_LEAP_HEIGHT)
                                + " from where you are, on the ground or in the air."),
                new Section("In the air",
                        "A ranged weapon: usable in the air while a hammer's smash throws "
                                + "you up, where you hang while drawing it and nothing can "
                                + "hurt you until the shot. Each shot throws you higher "
                                + "still.")));
    }

    private static Profile spear(Spear spear) {
        return new Profile("Fire Spear", "Charged · Piercing", spear.getDamage(),
                spear.getRange(), spear.getKnockback(), List.of(
                new Section("How to use",
                        "Hold J for " + seconds(spear.getChargeTicks())
                                + " to aim it, walking at "
                                + percent(GameSettings.SPEAR_CHARGE_WALKING_SHARE)
                                + " of your speed, then let go to throw it. It aims like the "
                                + "staff, at the nearest enemy within "
                                + blocks(GameSettings.SPEAR_LOCK_RANGE)
                                + ", flying ones first."),
                new Section("Thrown",
                        "It flies " + blocksPerSecond(GameSettings.SPEAR_SPEED)
                                + " straight through everyone it touches, in the air too: each "
                                + "takes " + spear.getDamage() + " damage, is knocked back "
                                + blocks(spear.getKnockback()) + " and set on fire for "
                                + seconds(GameSettings.SPEAR_BURN_TICKS)
                                + ". It strikes down every enemy bullet within "
                                + blocks(GameSettings.SPEAR_CUT_RADIUS)
                                + " of its way, and sticks in the ground "
                                + blocks(spear.getRange()) + " away."),
                new Section("Burning",
                        "A burning enemy loses 1 hp every "
                                + seconds(GameSettings.BURN_TICKS_PER_HP)
                                + ", runs about in panic "
                                + percent(GameSettings.BURN_SPEED_BONUS)
                                + " faster than usual, and can neither attack nor raise a "
                                + "shield."),
                new Section("Calling it back",
                        "Press J while it is out to call it back from wherever it is. It "
                                + "flies back to your hand "
                                + blocksPerSecond(GameSettings.RETURNING_SPEAR_SPEED)
                                + ", hitting everyone within "
                                + blocks(GameSettings.RETURNING_SPEAR_HIT_RADIUS)
                                + " of its way for " + GameSettings.RETURNING_SPEAR_DAMAGE
                                + " damage each, without setting them on fire. It pulls "
                                + "every mob it hits towards you, "
                                + blocks(GameSettings.RETURNING_SPEAR_KNOCKBACK)
                                + "; players it only hurts. It strikes down enemy bullets "
                                + "on the way. Once it is back, you wait "
                                + seconds(spear.getAttackInterval())
                                + " before you can throw it again."),
                new Section("In the air",
                        "Usable in the air while a hammer's smash throws you up, where you "
                                + "hang while aiming it and nothing can hurt you until the "
                                + "charge is over. It can be called back in the air at any "
                                + "time.")));
    }
}
