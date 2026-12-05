package game.interactor.gameModel;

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
    CREEPER_EXPLODE;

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
            case BULLET_EXPLODE, ZOMBIE, CREEPER_IGNITE, CREEPER_EXPLODE -> false;
            default -> true;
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
