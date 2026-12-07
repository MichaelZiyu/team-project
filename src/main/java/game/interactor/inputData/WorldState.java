package game.interactor.inputdata;

import game.interactor.gamemodel.Skin;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.EntityType;
import game.interactor.gamemodel.entities.Mark;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.entities.SkinWearer;
import game.interactor.gamemodel.entities.robots.Mob;
import game.interactor.gamemodel.items.weapons.WeaponKind;
import game.interactor.gamemodel.systems.inventorysystem.Wielding;
import game.interactor.gamemodel.systems.systemboundaries.WorldSpot;
import game.interactor.outputdata.commands.SystemCommand;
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
   * @param skin its skin; the default one unless it wears another, as players may
   * @param mark the place it marks, which a mob may; null for none
   * @param cooldown how much of the wait before a player's weapon in hand is ready again is
   *     left, as a share of all of it; 0 once it is ready, and for anyone else
   * @param charge how far a player's weapon in hand is charged, from 0 to 1; 0 while not
   *     charging, and for anyone else
   * @param respawnX where a player comes back to life, x in world pixels; 0, the world's origin,
   *     until they light a save point, and for anyone else
   * @param respawnY where a player comes back to life, y in world pixels, likewise
   * @param litSavePoints the save points a player lit, by where they come back to life at each,
   *     in the order lit; none for anyone else
   */
  public record EntityState(
      double x, double y, String animation, Integer hp, EntityType type,
      Double elevation, Wielding wielding, int level, int exp,
      Skin skin, Mark mark, double cooldown, double charge, double respawnX, double respawnY,
      List<WorldSpot> litSavePoints) {

    /** Keeps the save points as they are. */
    public EntityState {
      litSavePoints = List.copyOf(litSavePoints);
    }

    /** A state that marks nothing, with no weapon cooling down. */
    public EntityState(
        double x, double y, String animation, Integer hp, EntityType type,
        Double elevation, Wielding wielding, int level, int exp, Skin skin) {
      this(x, y, animation, hp, type, elevation, wielding, level, exp, skin, null);
    }

    /** A state with no weapon cooling down. */
    public EntityState(
        double x, double y, String animation, Integer hp, EntityType type,
        Double elevation, Wielding wielding, int level, int exp, Skin skin, Mark mark) {
      this(x, y, animation, hp, type, elevation, wielding, level, exp, skin, mark, 0);
    }

    /** A state of someone not charging, who comes back to life at the world's origin. */
    public EntityState(
        double x, double y, String animation, Integer hp, EntityType type,
        Double elevation, Wielding wielding, int level, int exp, Skin skin, Mark mark,
        double cooldown) {
      this(x, y, animation, hp, type, elevation, wielding, level, exp, skin, mark, cooldown,
          0, 0, 0, List.of());
    }
  }

  /**
   * How finely a cooldown or charge is sent: in hundredths, enough for a bar to fill smoothly.
   */
  private static final double BAR_PRECISION = 100;

  /** Every kind of mark, as alternatives. */
  private static final String MARKS = Arrays.stream(Mark.Kind.values())
      .map(Mark.Kind::name)
      .collect(Collectors.joining("|"));

  /** A number as Double.toString writes it, possibly negative or in E notation. */
  private static final String NUMBER = "-?\\d+(?:\\.\\d+)?(?:E-?\\d+)?";

  /** A spot, its x then its y: say, where someone comes back to life at a save point. */
  private static final String SPOT = NUMBER + ":" + NUMBER;

  /** Every kind of entity, as alternatives. */
  private static final String TYPES = Arrays.stream(EntityType.values())
      .map(EntityType::name)
      .collect(Collectors.joining("|"));

  /**
   * The x, y, animation, then hp, kind, elevation, weapons, level and experience, cooldown,
   * charge, respawn point, lit save points, skin and mark if sent: the y's own minus sign follows the separating one.
   */
  private static final Pattern STATE =
      Pattern.compile("(" + NUMBER + ")-(" + NUMBER + "),([A-Za-z]+(?:-[a-z]+)?)"
          + "(?:,(\\d{1,9}))?(?:,(" + TYPES + ")(?:,(" + NUMBER + "))?"
          + "(?:,holding-([a-z]+)-([a-z]+)-(ranged|melee))?"
          + "(?:,level-(\\d{1,9})-(\\d{1,9}))?"
          + "(?:,cooldown-(" + NUMBER + "))?"
          + "(?:,charge-(" + NUMBER + "))?"
          + "(?:,respawn-(" + NUMBER + "):(" + NUMBER + "))?"
          + "(?:,lit-(" + SPOT + "(?:_" + SPOT + ")*))?"
          + "(?:,skin-([a-z0-9]+))?"
          + "(?:,mark-(" + MARKS + ")-(" + NUMBER + "):(" + NUMBER + "):(" + NUMBER
          + "):(" + NUMBER + "))?)?");

  /**
   * Data map that store data to be synchornized, formatted as:
   *  String entity id: String for location and state.
   *
   * <p>e.g.:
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
   * high it is if it is a mob in the air, what it holds, its progress, how far its weapon in
   * hand has cooled down and where it comes back to life if it is a player, its skin if it wears
   * one, and what it marks if it is a mob that does. Players' jumps are not shared.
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
    if (entity instanceof Mob && !entity.isOnGround()) {
      state += "," + entity.getElevation();
    }
    if (entity instanceof Player player) {
      Wielding wielding = player.getWielding();
      if (!wielding.equals(Wielding.BARE_HANDS)) {
        state += ",holding-" + wielding.ranged() + "-" + wielding.melee() + "-"
            + wielding.inHand().name().toLowerCase(Locale.ROOT);
      }
      state += ",level-" + entity.getStats().getLevel() + "-" + entity.getStats().getExp();
      double cooldown = Math.ceil(player.getCooldownLeft() * BAR_PRECISION)
          / BAR_PRECISION;
      if (cooldown > 0) {
        state += ",cooldown-" + cooldown;
      }
      // Down, so that it is full only once charged.
      double charge = Math.floor(player.getChargeProgress() * BAR_PRECISION) / BAR_PRECISION;
      if (charge > 0) {
        state += ",charge-" + charge;
      }
      double[] respawn = player.getRespawnPoint();
      if (respawn[0] != 0 || respawn[1] != 0) { // The world's origin goes without saying.
        state += ",respawn-" + respawn[0] + ":" + respawn[1];
      }
      List<WorldSpot> lit = player.getLitSavePoints();
      if (!lit.isEmpty()) {
        state += ",lit-" + lit.stream()
            .map(spot -> spot.x() + ":" + spot.y())
            .collect(Collectors.joining("_"));
      }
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

  /**
   * Adds commands for the other players to carry out.
   *
   * @param added the commands
   */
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
    String cooldown = matcher.group(12);
    String charge = matcher.group(13);
    String respawnX = matcher.group(14);
    String lit = matcher.group(16);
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
        Skin.of(matcher.group(17)),
        readMark(matcher.group(18), matcher.group(19), matcher.group(20),
            matcher.group(21), matcher.group(22)),
        cooldown == null ? 0 : Double.parseDouble(cooldown),
        charge == null ? 0 : Double.parseDouble(charge),
        respawnX == null ? 0 : Double.parseDouble(respawnX),
        respawnX == null ? 0 : Double.parseDouble(matcher.group(15)),
        lit == null ? List.of() : readSpots(lit));
  }

  /** Reads spots written one after another, such as "1.0:-2.0_3.5:4.0". */
  private static List<WorldSpot> readSpots(String written) {
    List<WorldSpot> spots = new ArrayList<>();
    for (String spot : written.split("_")) {
      // The y's own minus sign follows the separating colon.
      int colon = spot.indexOf(':', 1);
      spots.add(new WorldSpot(Double.parseDouble(spot.substring(0, colon)),
          Double.parseDouble(spot.substring(colon + 1))));
    }
    return spots;
  }

  private static Mark readMark(String kind, String x, String y, String height, String width) {
    return kind == null ? null : new Mark(Mark.Kind.valueOf(kind),
        Double.parseDouble(x), Double.parseDouble(y), Double.parseDouble(height),
        Double.parseDouble(width));
  }
}
