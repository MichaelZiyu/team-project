package game.interactor;

import common.InitializeGameData;
import game.data.GamePersistenceBoundary;
import game.data.LoadTextureBoundary;
import game.interactor.gamemodel.Skin;
import game.interactor.gamemodel.daynight.SunPosition;
import game.interactor.gamemodel.entities.Entity;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.entities.SkinWearer;
import game.interactor.gamemodel.entities.robots.Mob;
import game.interactor.gamemodel.entities.robots.MobGenerator;
import game.interactor.gamemodel.scene.Caves;
import game.interactor.gamemodel.scene.ShieldBars;
import game.interactor.gamemodel.scene.WeaponBars;
import game.interactor.gamemodel.systems.systemboundaries.WorldSpot;
import game.interactor.gamemodel.worldmap.TerrainMapTiles;
import game.interactor.gamemodel.worldmap.GeneratedAtlas;
import game.interactor.inputdata.TravelCommand;
import game.interactor.outputdata.TravelOffer;
import game.interactor.outputdata.WorldAtlas;
import game.interactor.gamemodel.scene.Effects;
import game.interactor.gamemodel.scene.Entities;
import game.interactor.gamemodel.scene.EntityStatsBars;
import game.interactor.gamemodel.scene.ExperienceBar;
import game.interactor.gamemodel.scene.Filter;
import game.interactor.gamemodel.scene.Fixtures;
import game.interactor.gamemodel.scene.GameInfo;
import game.interactor.gamemodel.scene.GameMap;
import game.interactor.gamemodel.scene.HealthBar;
import game.interactor.gamemodel.scene.HeldItems;
import game.interactor.gamemodel.scene.Hotbar;
import game.interactor.gamemodel.scene.InteractPrompt;
import game.interactor.gamemodel.scene.StrugglePrompt;
import game.interactor.gamemodel.scene.Marks;
import game.interactor.gamemodel.scene.Minimap;
import game.interactor.gamemodel.scene.Scene;
import game.interactor.gamemodel.scene.StatusEffects;
import game.interactor.gamemodel.systems.InteractiveSystem;
import game.interactor.gamemodel.systems.inventorysystem.Inventory;
import game.interactor.gamemodel.weather.Ground;
import game.interactor.gamemodel.weather.Weather;
import game.interactor.gamemodel.weather.WeatherLayer;
import game.interactor.inputboundaries.GameWorldBoundary;
import game.interactor.inputdata.CommandType;
import game.interactor.inputdata.PlayerCommand;
import game.interactor.inputdata.SkinCommand;
import game.interactor.inputdata.WorldState;
import game.interactor.outputdata.RenderableData;
import game.settings.GameSettings;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Represents the local game world and manages its lifecycle.
 *
 * <p>Responsible for coordinating scene updates, dispatching player
 * commands, synchronizing world states, and providing renderable
 * snapshots.
 */
public class World implements GameWorldBoundary, Serializable {
  private static final long serialVersionUID = 1L;

  /**
   * Scenes that constitute the game world, in update order.
   */
  private List<Scene> sceneList;

  /**
   * The player controlled by the local user.
   */
  private Player player;

  private long seed;

  /** Generates the world's mobs and lets go of strays; see {@link #mobGenerator}. */
  private transient MobGenerator mobGenerator;

  /** How much of the way to the height it should be at the camera moves each tick. */
  private static final double CAMERA_EASE = 0.12;

  /**
   * How high the camera is lifted, in pixels: to the ground the player last stood on, so that
   * their jumps are seen, and easing to new heights. NaN until it has followed them.
   */
  private transient double cameraLift = Double.NaN;

  /** How high the player's feet were when they last stood on the ground, in pixels. */
  private transient double standingElevation;

  /** Where the player's feet were at the last tick, to see them sent somewhere else. */
  private transient double[] lastFeet;

  /** Whether this is someone else's world, whose host decides about its mobs. */
  private transient volatile boolean visiting;

  /**
   * Indicates whether the current game session should terminate.
   */
  private transient boolean end = false;

  /**
   * Maps movement commands to actions performed by the local player.
   *
   * <p>Each action resolves the current player at execution time,
   * allowing the player instance to be replaced when a world is loaded.
   */
  private transient Map<PlayerCommand.MovementCommandType, Runnable> movementCommands;

  /** Which weapon key is held, to read the number keys by. */
  private transient ItemKeys itemKeys;

  /** Whether the key that shows the game's information is held: it toggles once a press. */
  private transient boolean infoKeyHeld;

  /** The pictures of the terrain that maps are drawn with, kept for as long as the map. */
  private transient TerrainMapTiles mapTiles;

  private GamePersistenceBoundary gameLoader;
  private LoadTextureBoundary textureLoader;

  /**
   * Creates a world that is not yet initialized.
   *
   * @param gameLoader loads and saves worlds
   * @param textureLoader loads the images
   */
  public World(GamePersistenceBoundary gameLoader,
         LoadTextureBoundary textureLoader) {
    this.gameLoader = gameLoader;
    this.textureLoader = textureLoader;
  }

  /**
   * Advances the game world by one simulation tick.
   * All scenes are updated sequentially, then whatever happens
   * between entities, then who is in the world.
   */
  @Override
  public void tick() {
    applyRequests();
    for (Scene scene : sceneList) {
      scene.tick(this);
    }
    InteractiveSystem.tick();
    updateEntities();
    followGround();
  }

  /**
   * Moves the camera's height towards the ground the player last stood on, or lower while they
   * fall below it: up a cliff they jumped onto, or down one they jumped from.
   */
  private void followGround() {
    if (player == null) {
      return;
    }
    if (player.isOnGround()) {
      standingElevation = player.getElevation();
    }
    double wanted = Math.min(standingElevation, player.getElevation());
    double[] feet = player.getLocation().clone();
    // Sent elsewhere, such as into a cave or back to where they respawn: straight there.
    boolean moved = lastFeet != null
        && Math.hypot(feet[0] - lastFeet[0], feet[1] - lastFeet[1]) > Ground.BLOCK_PX;
    lastFeet = feet;
    cameraLift = Double.isNaN(cameraLift) || moved
        ? wanted
        : cameraLift + (wanted - cameraLift) * CAMERA_EASE;
  }

  /** Carries out what was asked of the scenes from other threads, without time passing. */
  @Override
  public void applyRequests() {
    for (Scene scene : sceneList) {
      scene.applyRequests();
    }
  }

  /**
   * Removes entities that died, and adds the mobs others brought into the world and newly
   * generated ones, unless the host does.
   */
  private void updateEntities() {
    Entities characters = entities();
    List<Mob.Offspring> born = new ArrayList<>();
    for (Entity entity : characters.getEntities()) {
      entity.updateDead();
      if (entity instanceof Mob mob) {
        born.addAll(mob.takeOffspring());
      }
      // Dead players stay, until they choose to respawn.
      if (entity.isDead() && !(entity instanceof Player)) {
        characters.removeEntity(entity);
      }
    }
    if (visiting) {
      return;
    }
    for (Mob.Offspring child : born) {
      Entity mob = child.type().create("mob-" + UUID.randomUUID(), textureLoader);
      mob.setLocation(child.x(), child.y());
      mob.knockBack(child.knockbackX(), child.knockbackY());
      mob.loadTexture();
      characters.addEntity(mob);
    }
    for (Mob stray : mobGenerator().strays(characters.getEntities())) {
      characters.removeEntity(stray);
    }
    for (Mob mob : mobGenerator().tick(
        characters.getEntities(), isNight(), getMap().terrain(), textureLoader)) {
      mob.loadTexture();
      characters.addEntity(mob);
    }
  }

  /** Returns the world's mob generator, made anew for a world loaded from a save. */
  private MobGenerator mobGenerator() {
    if (mobGenerator == null) {
      mobGenerator = new MobGenerator();
    }
    return mobGenerator;
  }

  /** Returns whether the sun is below the horizon. */
  private boolean isNight() {
    return SunPosition.at(filter().clock().timeOfDay()).elevation() < 0;
  }

  /** Returns everyone in view: in a cave, only the player, whom nobody else can reach there. */
  private List<Entity> entitiesInView() {
    return player.isCollidable() ? entities().getEntities() : List.of(player);
  }

  /**
   * Synchronizes the local game world with an external world state.
   *
   * @param state the received world state
   */
  @Override
  public void synchronize(WorldState state) {
    if (state == null) {
      return;
    }
    Map<String, WorldState.EntityState> others = new HashMap<>();
    state.getState().forEach((id, value) -> {
      WorldState.EntityState read =
          value instanceof String text ? WorldState.parse(text) : null;
      if (read != null) {
        others.put(id, read);
      }
    });

    // Other computers' entities that are no longer listed have died or left.
    Entities characters = entities();
    for (Entity entity : characters.getEntities()) {
      if (!entity.isLocal() && !others.containsKey(entity.getId())) {
        characters.removeEntity(entity);
      }
    }

    others.forEach((id, read) -> {
      Entity entity = characters.getEntity(id);
      if (entity == null) {
        entity = read.type().create(id, textureLoader);
        entity.loadTexture();
        characters.addEntity(entity);
      } else if (entity.isLocal()) {
        return;
      }
      if (entity instanceof SkinWearer wearer) {
        wearer.setSkin(read.skin());
      }
      if (entity instanceof Mob mob) {
        mob.showMark(read.mark());
      }
      entity.follow(read.x(), read.y());
      entity.followElevation(read.elevation());
      entity.show(read.animation());
      if (entity instanceof Player other) {
        other.wield(read.wielding());
        other.followCooldown(read.cooldown());
        other.followCharge(read.charge());
        other.setRespawnPoint(read.respawnX(), read.respawnY());
        other.followLitSavePoints(read.litSavePoints());
        other.getStats().setProgress(read.level(), read.exp());
      }
      if (read.hp() != null) {
        entity.getStats().setHp(read.hp());
      }
    });

    InteractiveSystem.execute(state.getCommands());
  }

  /**
   * Returns the local player's state, and what attacks did in the last
   * tick, to tell the others. Other players' states are left out: their
   * own computers tell the others about them.
   */
  @Override
  public WorldState getLocalState() {
    WorldState state = new WorldState();
    state.addEntity(player);
    state.addCommands(InteractiveSystem.getCommands());
    return state;
  }

  @Override
  public WorldState getMobs() {
    WorldState state = new WorldState();
    for (Entity entity : entities().getEntities()) {
      if (entity instanceof Mob) {
        state.addEntity(entity);
      }
    }
    return state;
  }

  @Override
  public void setVisiting(boolean visiting) {
    this.visiting = visiting;
  }

  @Override
  public void setServerId(String serverId) {
    player.setServerId(serverId);
  }

  @Override
  public String getSky() {
    Filter filter = filter();
    WeatherLayer.LightningState lightning = filter.lightningState();
    return filter.clock().timeOfDay() + "," + filter.getWeather().name()
        + "," + lightning.strikes() + "," + lightning.secondsUntilStrike()
        + "," + lightning.strikeSeed() + "," + lightning.upcomingSeed();
  }

  /** A sky's parts: time of day, weather, and the lightning's strikes, countdown and two seeds. */
  private static final int SKY_PARTS = 6;

  /** How far apart two times of day must be before a visitor's clock is moved: about a second. */
  private static final double SKY_TIME_TOLERANCE = 1.0 / 600;

  @Override
  public void applySky(String sky) {
    if (sky == null) {
      return;
    }
    String[] parts = sky.split(",");
    if (parts.length != 2 && parts.length != SKY_PARTS) {
      return;
    }
    double timeOfDay;
    Weather weather;
    try {
      timeOfDay = Double.parseDouble(parts[0]);
      weather = Weather.valueOf(parts[1]);
    } catch (IllegalArgumentException notSky) {
      return;
    }
    Filter filter = filter();
    double apart = Math.abs(filter.clock().timeOfDay() - timeOfDay);
    if (Math.min(apart, 1 - apart) > SKY_TIME_TOLERANCE) {
      filter.clock().setTimeOfDay(timeOfDay);
    }
    if (filter.getWeather() != weather) {
      filter.setWeather(weather);
    }
    if (parts.length == SKY_PARTS) {
      try {
        filter.followLightning(new WeatherLayer.LightningState(
            Integer.parseInt(parts[2]), Double.parseDouble(parts[3]),
            Long.parseLong(parts[4]), Long.parseLong(parts[5])));
      } catch (NumberFormatException notLightning) {
        // The time and weather still apply; the lightning stays as it was.
      }
    }
  }

  @Override
  public long getSeed() {
    return seed;
  }

  /** Returns the scene that holds the time of day and the weather. */
  private Filter filter() {
    for (Scene scene : sceneList) {
      if (scene instanceof Filter filter) {
        return filter;
      }
    }
    throw new IllegalStateException("The world has no filter.");
  }

  /** Returns the world's filter scene, or null before initialization. */
  public Filter getFilter() {
    return sceneOf(Filter.class);
  }

  /** Returns the world's caves scene, or null before initialization. */
  public Caves getCaves() {
    return sceneOf(Caves.class);
  }

  /** Returns the world's map scene, or null before initialization. */
  public GameMap getMap() {
    return sceneOf(GameMap.class);
  }

  /**
   * Returns the local player's inventory.
   *
   * @return the inventory
   */
  public Inventory getPlayerInventory() {
    return player.getInventory();
  }

  /** Returns this computer's player. */
  Player getLocalPlayer() {
    return player;
  }

  /** Returns the hotbar scene, or null before initialization. */
  public Hotbar getHotbar() {
    return sceneOf(Hotbar.class);
  }

  /**
   * Returns how high the local player's feet are above the lowest ground.
   *
   * @return the height, in pixels
   */
  public double getPlayerElevation() {
    return player.getElevation();
  }

  /** Returns the local player's skin. */
  public Skin getPlayerSkin() {
    return player.getSkin();
  }

  /** Returns the local player's world location, or null before initialization. */
  public double[] getPlayerLocation() {
    return player != null ? player.getLocation() : null;
  }

  private <T extends Scene> T sceneOf(Class<T> type) {
    if (sceneList == null) {
      return null;
    }
    for (Scene scene : sceneList) {
      if (type.isInstance(scene)) {
        return type.cast(scene);
      }
    }
    return null;
  }

  /**
   * Dispatches a command issued by the local player.
   *
   * <p>Movement commands are mapped to player actions, while other
   * commands are handled directly by the world.
   *
   * <p>Movement entries must be registered before dispatch to avoid a null action.
   *
   * @param command the command issued by the local player
   */
  @Override
  public void handlePlayerCommand(CommandType command) {
    if (command instanceof PlayerCommand.MovementCommandType movement) {
      movementCommands.get(movement).run();
    } else if (command instanceof PlayerCommand.SlotCommandType number) {
      itemKeys.numberKey(number.slot(), player);
    } else if (command instanceof PlayerCommand.WeaponKeyCommandType key) {
      itemKeys.weaponKey(key, player);
    } else if (command instanceof SkinCommand change) {
      player.setSkin(change.skin());
    } else if (command instanceof TravelCommand travel) {
      travel(new WorldSpot(travel.arrivalX(), travel.arrivalY()));
    } else if (command instanceof PlayerCommand.OtherCommandType other) {
      switch (other) {
        case ATTACK -> player.attack();
        case CANCEL_ATTACK -> player.stopAttacking();
        case TRANSFORM -> player.transformItem();
        case SHIELD -> player.raiseShield();
        case CANCEL_SHIELD -> player.lowerShield();
        case JUMP -> player.jump();
        case INTERACT -> player.interact();
        case CANCEL_INTERACT -> player.letGoOfInteract();
        case TOGGLE_INFO -> toggleInfo();
        case CANCEL_TOGGLE_INFO -> infoKeyHeld = false;
        case EXIT -> this.end = true;
        case RESPAWN -> respawn();
        default -> {
          // Nothing to do.
        }
      }
    }
  }

  /** Shows the game's information if it is hidden and hides it if not, once a press. */
  private void toggleInfo() {
    if (!infoKeyHeld) {
      sceneOf(GameInfo.class).toggle();
    }
    infoKeyHeld = true;
  }

  /**
   * Takes the local player to a save point, if someone in the world lit it: they may travel only
   * between lit save points, and never while dead.
   */
  private void travel(WorldSpot arrival) {
    boolean lit = players(entities()).stream().anyMatch(someone -> someone.hasLit(arrival));
    if (lit && !isPlayerDead()) {
      getCaves().leave();
      player.travelTo(arrival);
    }
  }

  @Override
  public TravelOffer takeTravelOffer() {
    WorldSpot from = player == null ? null : player.takeTravelRequest();
    if (from == null) {
      return null;
    }
    GeneratedAtlas atlas = openAtlasNow();
    return new TravelOffer(atlas, atlas.savePointArrivingAt(from));
  }

  @Override
  public WorldAtlas openAtlas() {
    return player == null ? null : openAtlasNow();
  }

  /** Opens a map of the world around the local player, in the overworld even from a cave. */
  private GeneratedAtlas openAtlasNow() {
    WorldSpot outside = getCaves().wayOut();
    if (outside == null) {
      double[] feet = player.getLocation();
      outside = new WorldSpot(feet[0], feet[1]);
    }
    return GeneratedAtlas.of(seed, player, outside, players(entities()));
  }

  /** Brings the local player back to life, out of any cave they were in. */
  private void respawn() {
    getCaves().leave();
    player.respawn();
  }

  /**
   * Initializes the world by loading an existing save or generating
   * a new world.
   *
   * <p>Runtime dependencies and command mappings are preserved.
   *
   * @param data the data required to initialize the game session
   */
  @Override
  public void initialize(InitializeGameData data) {
    InteractiveSystem.reset();
    InteractiveSystem.loadTexture(textureLoader);
    if (data.load()) {
      World world = gameLoader.loadGame(data.filename());

      this.player = world.player;
      cameraLift = Double.NaN; // Straight to where they are.
      this.sceneList = world.sceneList;
      this.seed = world.seed;

      Filter filter = sceneList.stream().filter(Filter.class::isInstance)
          .map(Filter.class::cast).findFirst().orElseThrow();
      GameMap map = sceneList.stream().filter(GameMap.class::isInstance)
          .map(GameMap.class::cast).findFirst().orElseThrow();

      map.initialize(
          seed,
          textureLoader,
          filter::terrainLight,
          filter,
          GameSettings.FRAME_WIDTH,
          GameSettings.FRAME_HEIGHT
      );

      filter.initialize(map.ground());
      // The tint and weather cover the view this game is drawn at, not the saved one.
      filter.setViewSize(GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT);
      Entities characters = entities();
      Fixtures fixtures = createFixtures(map, characters);
      // The trees and save points are not saved with the characters; stand them among them
      // again.
      characters.standAmong(map, fixtures);
      characters.standOn(map.ground());
      characters.startInteracting();
      // Only these three are saved whole; the other scenes are made again.
      this.sceneList = arrangeScenes(filter, characters, fixtures, map);
    } else {
      this.seed = data.seed();
      // The map's terrain is lit by the filter's sun and weather, and the weather's rain
      // and snow land on the map's terrain.
      Filter filter = new Filter();
      GameMap map = new GameMap(data.seed(), textureLoader, filter::terrainLight, filter,
          GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT);
      filter.initialize(map.ground());
      // The tint and weather cover the whole view, however big the window is.
      filter.setViewSize(GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT);

      Entities characters = new Entities();
      Fixtures fixtures = createFixtures(map, characters);
      characters.standAmong(map, fixtures);
      characters.standOn(map.ground());

      this.sceneList = arrangeScenes(filter, characters, fixtures, map);
      this.player = addPlayer(data.playerId());
      cameraLift = Double.NaN; // Straight to where they are.
    }
    player.takeStartingItems();
    this.end = false;

    initializeInput();
    loadTexture();
  }

  /**
   * Creates the fixtures of the map, such as its save points, kept around the local player and
   * lit by every player among the characters.
   */
  private Fixtures createFixtures(GameMap map, Entities characters) {
    return new Fixtures(() -> player, () -> players(characters),
        map.savePointSites(), map.ground(), textureLoader);
  }

  /** Returns every player among the characters. */
  private static List<Player> players(Entities characters) {
    return characters.getEntities().stream()
        .filter(Player.class::isInstance)
        .map(Player.class::cast)
        .toList();
  }

  /**
   * Puts the world's scenes in order, from the front to the back: caves are drawn over the
   * world, what is known of entities over them, and the hotbar, the minimap, the local player's
   * statistics and the game's information over everything, the weather's filter included. Fixtures lying flat are under the characters.
   */
  private List<Scene> arrangeScenes(
      Filter filter, Entities characters, Fixtures fixtures, GameMap map) {
    mapTiles = new TerrainMapTiles(map.terrain(), map.trees());
    return List.of(
        new Hotbar(() -> player, textureLoader,
            GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT),
        new ExperienceBar(() -> player, GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT),
        new Minimap(() -> player, () -> players(characters), mapTiles, map.savePointSites()),
        new HealthBar(() -> player),
        new GameInfo(() -> player),
        new InteractPrompt(() -> player),
        new StrugglePrompt(() -> player),
        new EntityStatsBars(this::entitiesInView, () -> player),
        new WeaponBars(this::entitiesInView),
        new ShieldBars(() -> player),
        new StatusEffects(this::entitiesInView, textureLoader),
        new Caves(map.terrain(), textureLoader, () -> player,
            GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT),
        filter,
        new HeldItems(this::entitiesInView, textureLoader),
        new Marks(this::entitiesInView, textureLoader),
        new Effects(),
        characters,
        fixtures,
        map
    );
  }

  private void initializeInput() {
    itemKeys = new ItemKeys();
    movementCommands = Map.of(
        PlayerCommand.MovementCommandType.MOVE_FORWARD,
        () -> player.startMovingForward(),

        PlayerCommand.MovementCommandType.CANCEL_FORWARD,
        () -> player.stopMovingForward(),

        PlayerCommand.MovementCommandType.MOVE_BACKWARD,
        () -> player.startMovingBackward(),

        PlayerCommand.MovementCommandType.CANCEL_BACKWARD,
        () -> player.stopMovingBackward(),

        PlayerCommand.MovementCommandType.MOVE_LEFT,
        () -> player.startMovingLeft(),

        PlayerCommand.MovementCommandType.CANCEL_LEFT,
        () -> player.stopMovingLeft(),

        PlayerCommand.MovementCommandType.MOVE_RIGHT,
        () -> player.startMovingRight(),

        PlayerCommand.MovementCommandType.CANCEL_RIGHT,
        () -> player.stopMovingRight(),

        PlayerCommand.MovementCommandType.RUN,
        () -> player.startRunning(),

        PlayerCommand.MovementCommandType.CANCEL_RUN,
        () -> player.stopRunning()
    );
  }

  /** Returns the scene that holds the characters. */
  private Entities entities() {
    for (Scene scene : sceneList) {
      if (scene instanceof Entities entities) {
        return entities;
      }
    }
    throw new IllegalStateException("The world has no characters.");
  }

  /**
   * Adds a player to the world, with its images loaded.
   *
   * @param id the player's id
   * @return the player added
   */
  public Player addPlayer(String id) {
    Player player = new Player(id, textureLoader);
    entities().addEntity(player);
    player.loadTexture();
    return player;
  }

  private void loadTexture() {
    Entities entities = entities();
    entities.setTextureLoader(textureLoader);
    for (Scene scene : sceneList) {
      scene.loadTexture();
    }
  }

  /**
   * Captures the current renderable state of the world.
   *
   * <p>Scenes are collected in back-to-front rendering order.
   * Character renderables are passed to subsequent scenes
   * for effects that depend on character positions.
   */
  @Override
  public RenderableData getSnapshot() {
    // The camera follows the player, lifted by the ground they stand on, not by their jumps.
    double[] feet = player.getLocation();
    double lift = Double.isNaN(cameraLift) ? player.getElevation() : cameraLift;
    double[] location = {feet[0], feet[1] + lift};

    List<RenderableData.Layer> layers = new ArrayList<>();
    List<RenderableData.RenderableItem> characters = new ArrayList<>();

    for (int i = sceneList.size() - 1; i >= 0; i--) {
      Scene scene = sceneList.get(i);

      List<RenderableData.Layer> sceneLayers =
          scene.getRenderableLayers(
              location[0],
              location[1],
              characters
          );

      layers.addAll(sceneLayers);

      if (scene instanceof Entities) {
        for (RenderableData.Layer layer : sceneLayers) {
          characters.addAll(layer.items());
        }
      }
    }

    // The frame's sound: the weather's rain loops and its thunder, from the filter, and the
    // fixtures' own. Then the sounds of what entities do, as the player hears them.
    Filter filter = getFilter();
    List<RenderableData.LoopingSound> loops = new ArrayList<>(filter.loopingSounds());
    loops.addAll(sceneOf(Fixtures.class).loopingSounds());
    List<RenderableData.SoundEvent> sounds = new ArrayList<>(filter.soundEvents());
    sounds.addAll(InteractiveSystem.getSoundEvents(player));
    return new RenderableData(
        location[0],
        location[1],
        layers,
        loops,
        sounds
    );
  }

  /**
   * Checks whether the current game session should terminate.
   *
   * @return true if the game session should terminate
   */
  @Override
  public boolean isEnd() {
    return end;
  }

  @Override
  public boolean isPlayerDead() {
    return player.getStats().getHp() == 0;
  }

  @Override
  public WorldState getWorldState() {
    WorldState state = new WorldState();
    for (Entity entity : entities().getEntities()) {
      state.addEntity(entity);
    }
    return state;
  }
}


