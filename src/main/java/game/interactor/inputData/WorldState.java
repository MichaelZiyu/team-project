package game.interactor.inputData;

import game.interactor.World;
import game.interactor.gameModel.entities.Entity;
import game.interactor.outputData.SystemCommand;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** World synchronization payload: entities' location data by ID, and commands to carry out. */
public class WorldState {

    /**
     * One player's state, read back: where they are, the animation they show and their hp.
     *
     * @param x the middle of their feet, in world pixels
     * @param y the bottom of their feet, in world pixels
     * @param animation the animation's folder name, such as "moveleft"
     * @param hp their hp; null if they play an older version, which does not send it
     */
    public record PlayerState(double x, double y, String animation, Integer hp) {}

    /** A number as Double.toString writes it, possibly negative or in E notation. */
    private static final String NUMBER = "-?\\d+(?:\\.\\d+)?(?:E-?\\d+)?";

    /** x, y, animation, then hp if sent: the y's own minus sign follows the separating one. */
    private static final Pattern STATE =
            Pattern.compile("(" + NUMBER + ")-(" + NUMBER + "),([A-Za-z]+)(?:,(\\d{1,9}))?");

    /**
     * data map that store data to be synchornized, formatted as:
     *  Stringplayerid: String for location and state
     *
     * e.g.:
     *  player1:1.0-130.5,moveleft,20
     */
    private Map<String, String> dataMap = new HashMap<>();

    /** What happened to players since the last synchronization. */
    private final List<SystemCommand> commands = new ArrayList<>();

    /** Creates an empty state, to add entities to. */
    public WorldState() {
    }

    /**
     * Creates a state from each player's state, by ID.
     *
     * @param data player ID to state, such as "1.0-130.5,moveleft,20"
     */
    public WorldState(Map<String, String> data) {
        this.dataMap = new HashMap<>(data);
    }

    /**
     * Adds an entity's state: its position, the animation it shows and its hp.
     *
     * @param entity the entity, named by its ID
     */
    public void addEntity(Entity entity) {
        double[] location = entity.getLocation();
        dataMap.put(entity.getId(),
                format(
                        location[0],
                        location[1],
                        entity.getStateMachine().getAnimationName(),
                        entity.getStats().getHp()));
    }

    public void addCommands(List<SystemCommand> added) {
        commands.addAll(added);
    }

    public List<SystemCommand> getCommands() {
        return List.copyOf(commands);
    }

    public Map<String, Object> getState() {
        return Map.copyOf(dataMap);
    }

    /**
     * Writes one player's state, such as "1.0-130.5,moveleft,20".
     *
     * @param x the middle of their feet, in world pixels
     * @param y the bottom of their feet, in world pixels
     * @param animation the animation's folder name
     * @param hp their hp
     * @return the state
     */
    public static String format(double x, double y, String animation, int hp) {
        return x + "-" + y + "," + animation + "," + hp;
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
        String hp = matcher.group(4);
        return new PlayerState(
                Double.parseDouble(matcher.group(1)),
                Double.parseDouble(matcher.group(2)),
                matcher.group(3),
                hp == null ? null : Integer.valueOf(hp));
    }
}
