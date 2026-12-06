package game.interactor.inputData;

import game.interactor.gameModel.Skin;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entities.Mark;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.entities.SkinWearer;
import game.interactor.gameModel.entities.robots.Mob;
import game.interactor.gameModel.items.weapons.WeaponKind;
import game.interactor.gameModel.systems.inventorysystem.Wielding;
import game.interactor.outputData.commands.SystemCommand;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** World synchronization payload: entities' location data by ID, and commands to carry out. */
public class WorldState {

    /**
     * One entity's state, read back: where it is, the animation it shows, its hp, its kind,
     * how high it is in the air, the item in its hand, its progress and its skin.
     *
     * @param x the middle of its feet, in world pixels
     * @param y the bottom of its feet, in world pixels
     * @param animation the animation's folder name, such as "moveleft"
     * @param hp its hp; null from an older version, which does not send it
     * @param type what kind of entity it is; a player from an older version
     * @param elevation how high its feet are, in pixels; null unless it is in the air
     * @param item the name of the item in its hand
     * @param level its level; 0 unless it is a player
     * @param exp its experience since then
     * @param skin its skin; the default one unless it wears another, as players and creepers may
     * @param mark the place it marks, which a mob may; null for none
     */
    public record EntityState(
            double x, double y, String animation, Integer hp, EntityType type,
            Double elevation, Wielding wielding, int level, int exp,
            Skin skin, Mark mark) {

        /** A state that marks nothing. */
        public EntityState(
                double x, double y, String animation, Integer hp, EntityType type,
                Double elevation, Wielding wielding, int level, int exp, Skin skin) {
            this(x, y, animation, hp, type, elevation, wielding, level, exp, skin, null);
        }
    }

    /** Every kind of mark, as alternatives. */
    private static final String MARKS = Arrays.stream(Mark.Kind.values())
            .map(Mark.Kind::name)
            .collect(Collectors.joining("|"));

    /** A number as Double.toString writes it, possibly negative or in E notation. */
    private static final String NUMBER = "-?\\d+(?:\\.\\d+)?(?:E-?\\d+)?";

    /** Every kind of entity, as alternatives. */
    private static final String TYPES = Arrays.stream(EntityType.values())
            .map(EntityType::name)
            .collect(Collectors.joining("|"));

    /**
     * x, y, animation, then hp, kind, elevation, weapons, level and experience, skin and mark if sent:
     * the y's own minus sign follows the separating one.
     */
    private static final Pattern STATE =
            Pattern.compile("(" + NUMBER + ")-(" + NUMBER + "),([A-Za-z]+(?:-[a-z]+)?)"
                    + "(?:,(\\d{1,9}))?(?:,(" + TYPES + ")(?:,(" + NUMBER + "))?"
                    + "(?:,holding-([a-z]+)-([a-z]+)-(ranged|melee))?"
                    + "(?:,level-(\\d{1,9})-(\\d{1,9}))?"
                    + "(?:,skin-([a-z0-9]+))?"
                    + "(?:,mark-(" + MARKS + ")-(" + NUMBER + "):(" + NUMBER + "):(" + NUMBER
                    + "):(" + NUMBER + "))?)?");

    /**
     * data map that store data to be synchornized, formatted as:
     *  String entity id: String for location and state
     *
     * e.g.:
     *  player1:1.0-130.5,moveleft,20,PLAYER
     */
    private Map<String, String> dataMap = new HashMap<>();

    /** What attacks did to entities since the last synchronization. */
    private final List<SystemCommand> commands = new ArrayList<>();

    /** Creates an empty state, to add entities to. */
    public WorldState() {
    }

    /**
     * Creates a state from each entity's state, by ID.
     *
     * @param data entity ID to state, such as "1.0-130.5,moveleft,20,PLAYER"
     */
    public WorldState(Map<String, String> data) {
        this.dataMap = new HashMap<>(data);
    }

    /**
     * Adds an entity's state: its position, the animation it shows, its hp and its kind, and how
     * high it is if it is in the air, what it holds and its progress if it is a player, its
     * skin if it wears one, and what it marks if it is a mob that does. How high it is is sent
     * while it is in the air, so that others see players' jumps and mobs' leaps.
     *
     * @param entity the entity, named by its ID
     */
    public void addEntity(Entity entity) {
        double[] location = entity.getLocation();
        String state = format(
                location[0],
                location[1],
                entity.getStateMachine().getAnimationName(),
                entity.getStats().getHp(),
                entity.getType());
        if (!entity.isOnGround()) {
            state += "," + entity.getElevation();
        }
        if (entity instanceof Player player) {
            Wielding wielding = player.getWielding();
            if (!wielding.equals(Wielding.BARE_HANDS)) {
                state += ",holding-" + wielding.ranged() + "-" + wielding.melee() + "-"
                        + wielding.inHand().name().toLowerCase(Locale.ROOT);
            }
            state += ",level-" + entity.getStats().getLevel() + "-" + entity.getStats().getExp();
        }
        if (entity instanceof SkinWearer wearer && wearer.getSkin() != Skin.DEFAULT) {
            state += ",skin-" + wearer.getSkin().getId();
        }
        if (entity instanceof Mob mob && mob.getMark() != null) {
            Mark mark = mob.getMark();
            state += ",mark-" + mark.kind().name() + "-" + mark.x() + ":" + mark.y()
                    + ":" + mark.height() + ":" + mark.width();
        }
        dataMap.put(entity.getId(), state);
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
     * Writes one entity's state, such as "1.0-130.5,moveleft,20,PLAYER".
     *
     * @param x the middle of its feet, in world pixels
     * @param y the bottom of its feet, in world pixels
     * @param animation the animation's folder name
     * @param hp its hp
     * @param type what kind of entity it is
     * @return the state
     */
    public static String format(double x, double y, String animation, int hp, EntityType type) {
        return x + "-" + y + "," + animation + "," + hp + "," + type.name();
    }

    /**
     * Reads one entity's state back.
     *
     * @param state a state as {@link #addEntity} writes it
     * @return the state, or null if it is not one
     */
    public static EntityState parse(String state) {
        if (state == null) {
            return null;
        }
        Matcher matcher = STATE.matcher(state);
        if (!matcher.matches()) {
            return null;
        }
        String hp = matcher.group(4);
        String type = matcher.group(5);
        String elevation = matcher.group(6);
        String ranged = matcher.group(7);
        String level = matcher.group(10);
        return new EntityState(
                Double.parseDouble(matcher.group(1)),
                Double.parseDouble(matcher.group(2)),
                matcher.group(3),
                hp == null ? null : Integer.valueOf(hp),
                type == null ? EntityType.PLAYER : EntityType.valueOf(type),
                elevation == null ? null : Double.valueOf(elevation),
                ranged == null ? Wielding.BARE_HANDS : new Wielding(ranged, matcher.group(8),
                        WeaponKind.valueOf(matcher.group(9).toUpperCase(Locale.ROOT))),
                level == null ? 0 : Integer.parseInt(level),
                level == null ? 0 : Integer.parseInt(matcher.group(11)),
                Skin.of(matcher.group(12)),
                readMark(matcher.group(13), matcher.group(14), matcher.group(15),
                        matcher.group(16), matcher.group(17)));
    }

    private static Mark readMark(String kind, String x, String y, String height, String width) {
        return kind == null ? null : new Mark(Mark.Kind.valueOf(kind),
                Double.parseDouble(x), Double.parseDouble(y), Double.parseDouble(height),
                Double.parseDouble(width));
    }
}
