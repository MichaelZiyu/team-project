package game.interactor.gameModel.entityStates;

import java.util.Locale;

/**
 * Names an entity's animations. Each name is the folder its images are in, inside the entity's
 * own texture folder, such as "moveforward" or "attackleft-sword".
 */
final class Animation {

    static final String REST = "rest";

    private static final String ATTACK = "attack";
    private static final String MOVE = "move";
    private static final String CHARGED = "charged";
    private static final String GLOWING = "glowing";
    private static final String JUMP = "jump";

    /** What goes between standing or walking and the stance it is in. */
    private static final String STANCE = "-";

    private Animation() {
    }

    static String moving(Direction direction) {
        return switch (direction) {
            case UP -> "moveforward";
            case DOWN -> "movebackward";
            case LEFT -> "moveleft";
            case RIGHT -> "moveright";
        };
    }

    /** Names the animation of attacking with an item, or of using it. */
    static String attacking(Direction direction, String item) {
        return ATTACK + suffix(direction) + "-" + item;
    }

    /**
     * Names the animation of being in the air, such as jumping. Entities need not have one: those
     * without go on walking or standing.
     */
    static String jumping(Direction direction) {
        return JUMP + suffix(direction);
    }

    /** Names the animation of an item flashing, now that it is charged. */
    static String charged(Direction direction, String item) {
        return CHARGED + suffix(direction) + "-" + item;
    }

    /**
     * Names the animation of an item glowing, charged, after its flash, until it is let go of.
     * Items need not have one: those without show charging it again.
     */
    static String glowing(Direction direction, String item) {
        return GLOWING + suffix(direction) + "-" + item;
    }

    /** Names the animation of holding a pose, such as "shield". */
    static String posing(String pose, Direction direction) {
        return pose + suffix(direction);
    }

    /**
     * Names standing or walking in a stance, such as "rest-burrowed": the same animation, as an
     * entity in that stance shows it.
     *
     * @param name standing or walking, such as "moveleft"
     * @param stance the stance, or null for none
     */
    static String inStance(String name, String stance) {
        return stance == null ? name : name + STANCE + stance;
    }

    /** Returns the stance an animation of standing or walking is in, or null for none. */
    static String stanceOf(String name) {
        int at = name.indexOf(STANCE);
        return at < 0 || isAction(name) ? null : name.substring(at + 1);
    }

    /** Returns an animation of standing or walking without its stance, such as "moveleft". */
    static String withoutStance(String name) {
        int at = name.indexOf(STANCE);
        return at < 0 || isAction(name) ? name : name.substring(0, at);
    }

    /**
     * Returns whether an animation shows an action rather than walking or standing, in any
     * stance. Its images have room around the entity, for what it holds.
     */
    static boolean isAction(String name) {
        int at = name.indexOf(STANCE);
        String base = at < 0 ? name : name.substring(0, at);
        return !base.equals(REST) && !base.startsWith(MOVE);
    }

    private static String suffix(Direction direction) {
        return direction.name().toLowerCase(Locale.ROOT);
    }
}
