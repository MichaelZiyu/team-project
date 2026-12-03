package game.interactor.inputData;

import game.interactor.World;
import game.interactor.gameModel.entities.Entity;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** World synchronization payload mapping entity IDs to their location data. */
public class WorldState {

    /**
     * One player's state, read back: where they are and the animation they show.
     *
     * @param x the middle of their feet, in world pixels
     * @param y the bottom of their feet, in world pixels
     * @param animation the animation's folder name, such as "moveleft"
     */
    public record PlayerState(double x, double y, String animation) {}

    /** A number as Double.toString writes it, possibly negative or in E notation. */
    private static final String NUMBER = "-?\\d+(?:\\.\\d+)?(?:E-?\\d+)?";

    /** x, then y, then the animation: the y's own minus sign follows the separating one. */
    private static final Pattern STATE =
            Pattern.compile("(" + NUMBER + ")-(" + NUMBER + "),([A-Za-z]+)");

    /**
     * data map that store data to be synchornized, formatted as:
     *  Stringplayerid: String for location and state
     *
     * e.g.:
     *  player1:1.0-130.5,moveleft
     */
    private Map<String, String> dataMap = new HashMap<>();

    /** Creates an empty state, to add entities to. */
    public WorldState() {
    }

    /**
     * Creates a state from each player's state, by ID.
     *
     * @param data player ID to state, such as "1.0-130.5,moveleft"
     */
    public WorldState(Map<String, String> data) {
        this.dataMap = new HashMap<>(data);
    }

    /**
     * Adds an entity's state: its position and the animation it shows.
     *
     * @param entity the entity, named by its ID
     */
    public void addEntity(Entity entity) {
        double[] location = entity.getLocation();
        dataMap.put(entity.getId(),
                format(location[0], location[1], entity.getStateMachine().getAnimationName()));
    }

    public Map<String, Object> getState() {
        return Map.copyOf(dataMap);
    }

    /**
     * Writes one player's state, such as "1.0-130.5,moveleft".
     *
     * @param x the middle of their feet, in world pixels
     * @param y the bottom of their feet, in world pixels
     * @param animation the animation's folder name
     * @return the state
     */
    public static String format(double x, double y, String animation) {
        return x + "-" + y + "," + animation;
    }

    /**
     * Reads one player's state back.
     *
     * @param state a state as {@link #format} writes it
     * @return the state, or null if it is not one
     */
    public static PlayerState parse(String state) {
        if (state == null) {
            return null;
        }
        Matcher matcher = STATE.matcher(state);
        if (!matcher.matches()) {
            return null;
        }
        return new PlayerState(
                Double.parseDouble(matcher.group(1)),
                Double.parseDouble(matcher.group(2)),
                matcher.group(3));
    }
}
