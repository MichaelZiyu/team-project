package game.interactor.gameModel.core;

import game.interactor.gameModel.Skin;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * The sounds of what happens between entities. To add one, list it here and give it a file named
 * after it: {@code STAFF_FIRE} is {@code sounds/actions/staff-fire.wav}. One with variants has a
 * numbered file for each, such as {@code step-1.wav}. Every skin but the default one has its own
 * version of the sounds players make: {@code sounds/actions/gpt/staff-fire.wav}.
 */
public enum Sound {
    STEP(4),
    JUMP,
    HURT,

    PUNCH,
    SWORD,
    HAMMER,
    /** The ground breaking under a hammer used in the air, along with its usual sound. */
    HAMMER_SMASH,
    POTION,
    LEVEL_UP,

    STAFF_CHARGE,
    STAFF_CHARGED,
    STAFF_FIRE,
    STAFF_TRANSFORM,
    BULLET_EXPLODE,

    /** Raising a shield. */
    SHIELD,
    /** A shield taking some of an attack's damage. */
    BLOCK,
    /** A shield turning an attack back. */
    PARRY,

    ZOMBIE,
    CREEPER_IGNITE,
    CREEPER_EXPLODE,

    /** A laser sniper drawing her rifle, then her aim locking, then the laser. */
    LASER_DRAW,
    LASER_LOCK,
    LASER_FIRE,
    SLIME_HOP,
    SLIME_LAND,
    SLIME_SPLIT,
    /** A fission beast tearing apart into maggots. */
    FISSION_SPLIT,
    MAGGOT_BITE,
    BAT_SHOOT,
    WEB_HIT,
    /** A sandworm going under the ground, coming up, moving under it, and biting. */
    SANDWORM_DIVE,
    SANDWORM_EMERGE,
    SANDWORM_BURROW,
    SANDWORM_BITE,
    GOLEM_STEP,
    GOLEM_WINDUP,
    GOLEM_SLAM,
    GOLEM_THROW,
    ROCK_HIT,
    /** A shadow mage's spell, and its dark bolt hitting. */
    MAGE_CAST,
    DARK_BOLT_HIT,
    /** A shadow mage's shadow appearing, her going to it, and her thrust. */
    MAGE_SHADOW,
    MAGE_TELEPORT,
    MAGE_THRUST,

    /** Swinging a moonlight sword, its charge being full, and its wave of moonlight going out. */
    MOONLIGHT_SWORD,
    MOONLIGHT_SWORD_CHARGED,
    SWORD_WAVE,
    SWORD_WAVE_HIT,
    /** Catching fire. */
    BURN,
    /** A fire spear being ready to throw, throwing it, its hitting someone, and calling it back. */
    SPEAR_CHARGED,
    SPEAR_THROW,
    SPEAR_HIT,
    SPEAR_RECALL,
    SPEAR_CATCH,
    /** A hammer starting to charge, and its charge being full. */
    HAMMER_CHARGE,
    HAMMER_CHARGED,
    /**
     * An electromagnetic bow charging, being ready, and shooting; its arrow sticking in someone,
     * and bursting.
     */
    ELECTRO_BOW_CHARGE,
    ELECTRO_BOW_CHARGED,
    ELECTRO_BOW_FIRE,
    ELECTRO_ARROW_HIT,
    ELECTRO_BLAST;

    private static final String FOLDER = "actions/";

    /** The sound's files, named under the game's sound folder, without the ending. */
    private final List<String> files;

    Sound() {
        files = List.of(getPath());
    }

    /** Creates a sound heard often, with variants that take turns at random. */
    Sound(int variants) {
        files = IntStream.rangeClosed(1, variants).mapToObj(i -> getPath() + "-" + i).toList();
    }

    private String getPath() {
        return FOLDER + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /** Returns the sound's file, or one of them at random. */
    public String getFile() {
        return getFile(Skin.DEFAULT);
    }

    /** Returns the sound's file, or one of them at random, as made by a player with a skin. */
    public String getFile(Skin skin) {
        List<String> choices = getFiles(skin);
        return choices.get((int) (Math.random() * choices.size()));
    }

    private List<String> getFiles(Skin skin) {
        if (skin == Skin.DEFAULT || !isMadeByPlayers()) {
            return files;
        }
        return files.stream()
                .map(file -> file.replace(FOLDER, FOLDER + skin.getId() + "/"))
                .toList();
    }

    private boolean isMadeByPlayers() {
        return switch (this) {
            case STEP, JUMP, HURT, PUNCH, SWORD, HAMMER, HAMMER_SMASH, POTION, LEVEL_UP,
                 STAFF_CHARGE, STAFF_CHARGED, STAFF_FIRE, STAFF_TRANSFORM, SHIELD, BLOCK, PARRY ->
                    true;
            default -> false;
        };
    }

    /** Returns every sound's files, for every skin, to load them all before the game starts. */
    public static List<String> getFiles() {
        return Arrays.stream(Skin.values())
                .flatMap(skin -> Arrays.stream(values()).map(sound -> sound.getFiles(skin)))
                .flatMap(List::stream)
                .distinct()
                .toList();
    }
}
