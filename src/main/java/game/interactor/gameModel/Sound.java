package game.interactor.gameModel;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * The sounds of what happens between entities. To add one, list it here and give it a file named
 * after it: {@code STAFF_FIRE} is {@code sounds/actions/staff-fire.wav}. One with variants has a
 * numbered file for each, such as {@code step-1.wav}.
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
    CREEPER_EXPLODE;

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
        return "actions/" + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /** Returns the sound's file, or one of them at random. */
    public String getFile() {
        return files.get((int) (Math.random() * files.size()));
    }

    /** Returns every sound's files, to load them all before the game starts. */
    public static List<String> getFiles() {
        return Arrays.stream(values()).flatMap(sound -> sound.files.stream()).toList();
    }
}
