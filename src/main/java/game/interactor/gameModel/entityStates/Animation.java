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
    private static final String JUMP = "jump";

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

    /** Names the animation of holding a pose, such as "shield". */
    static String posing(String pose, Direction direction) {
        return pose + suffix(direction);
    }

    /**
     * Returns whether an animation shows an action rather than walking or standing. Its images
     * have room around the entity, for what it holds.
     */
    static boolean isAction(String name) {
        return !name.equals(REST) && !name.startsWith(MOVE);
    }

    private static String suffix(Direction direction) {
        return direction.name().toLowerCase(Locale.ROOT);
    }
}
