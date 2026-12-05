package game.interactor;

import game.data.GamePersistenceBoundary;
import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.daynight.SunPosition;
import game.interactor.gameModel.systems.inventorysystem.Inventory;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.robots.Mob;
import game.interactor.gameModel.entities.robots.MobGenerator;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.weather.Weather;
import game.interactor.gameModel.weather.WeatherLayer;
import game.interactor.gameModel.scene.*;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.inputBoundaries.*;
import game.interactor.inputData.CommandType;
import game.interactor.inputData.PlayerCommand;
import game.interactor.inputData.SkinCommand;
import game.interactor.inputData.WorldState;
import game.interactor.outputData.RenderableData;
import game.settings.GameSettings;
import common.InitializeGameData;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents the local game world and manages its lifecycle.
 *
 * Responsible for coordinating scene updates, dispatching player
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

    /** Whether this is someone else's world, whose host decides about its mobs. */
    private transient volatile boolean visiting;

    /**
     * Indicates whether the current game session should terminate.
     */
    private transient boolean end = false;

    /**
     * Maps movement commands to actions performed by the local player.
     *
     * Each action resolves the current player at execution time,
     * allowing the player instance to be replaced when a world is loaded.
     */
    private transient Map<PlayerCommand.MovementCommandType, Runnable> movementCommands;

    private GamePersistenceBoundary gameLoader;
    private LoadTextureBoundary textureLoader;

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
        for (Scene scene : sceneList) {
            scene.tick(this);
        }
        InteractiveSystem.tick();
        updateEntities();
    }

    /** Removes entities that died, and adds newly generated mobs, unless the host does. */
    private void updateEntities() {
        Entities characters = entities();
        for (Entity entity : characters.getEntities()) {
            entity.updateDead();
            // Dead players stay, until they choose to respawn.
            if (entity.isDead() && !(entity instanceof Player)) {
                characters.removeEntity(entity);
            }
        }
        if (visiting) {
            return;
        }
        for (Mob mob : MobGenerator.tick(characters.getEntities(), isNight(), textureLoader)) {
            mob.loadTexture();
            characters.addEntity(mob);
        }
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
            if (entity instanceof Player other) {
                other.setSkin(read.skin());
            }
            entity.follow(read.x(), read.y());
            entity.followElevation(read.elevation());
            entity.show(read.animation());
            if (entity instanceof Player other) {
                other.hold(read.item());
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
        } catch (IllegalArgumentException notASky) {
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
     * Movement commands are mapped to player actions, while other
     * commands are handled directly by the world.
     *
     * Movement entries must be registered before dispatch to avoid a null action.
     *
     * @param command the command issued by the local player
     */
    @Override
    public void handlePlayerCommand(CommandType command) {
        if (command instanceof PlayerCommand.MovementCommandType movement) {
            movementCommands.get(movement).run();
        } else if (command instanceof PlayerCommand.SlotCommandType slot) {
            player.selectSlot(slot.slot());
        } else if (command instanceof SkinCommand change) {
            player.setSkin(change.skin());
        } else if (command instanceof PlayerCommand.OtherCommandType other) {
            switch (other) {
                case ATTACK -> player.attack();
                case CANCEL_ATTACK -> player.stopAttacking();
                case TRANSFORM -> player.transformItem();
                case SHIELD -> player.raiseShield();
                case CANCEL_SHIELD -> player.lowerShield();
                case JUMP -> player.jump();
                case EXIT -> this.end = true;
                case RESPAWN -> respawn();
            }
        }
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
     * Runtime dependencies and command mappings are preserved.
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
            // The trees are not saved with the characters; stand them among them again.
            entities().standAmong(map);
            entities().standOn(map.ground());
            entities().startInteracting();
            // Only these three are saved whole; the other scenes are made again.
            this.sceneList = arrangeScenes(filter, entities(), map);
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
            characters.standAmong(map);
            characters.standOn(map.ground());

            this.sceneList = arrangeScenes(filter, characters, map);
            this.player = addPlayer(data.playerId());
        }
        player.takeStartingItems();
        this.end = false;

        initializeMovementCommands();
        loadTexture();
    }

    /**
     * Puts the world's scenes in order, from the front to the back: caves are drawn over the
     * world, what is known of entities over them, and the hotbar over everything.
     */
    private List<Scene> arrangeScenes(Filter filter, Entities characters, GameMap map) {
        return List.of(
                new Hotbar(() -> player, textureLoader,
                        GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT),
                new EntityStatsBars(this::entitiesInView),
                new StatusEffects(this::entitiesInView, textureLoader),
                new Caves(map.terrain(), textureLoader, () -> player,
                        GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT),
                filter,
                new HeldItems(this::entitiesInView, textureLoader),
                new Effects(),
                characters,
                map
        );
    }

    private void initializeMovementCommands() {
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
     * Scenes are collected in back-to-front rendering order.
     * Character renderables are passed to subsequent scenes
     * for effects that depend on character positions.
     */
    @Override
    public RenderableData getSnapshot() {
        // The camera follows the player as drawn: lifted by the ground and their jumps.
        double[] feet = player.getLocation();
        double[] location = {feet[0], feet[1] + player.getElevation()};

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

        // The frame's sound: the weather's rain loops and its thunder, from the filter.
        // Then the sounds of what entities do, as the player hears them.
        Filter filter = getFilter();
        List<RenderableData.SoundEvent> sounds = new ArrayList<>(filter.soundEvents());
        sounds.addAll(InteractiveSystem.getSoundEvents(player));
        return new RenderableData(
                location[0],
                location[1],
                layers,
                filter.loopingSounds(),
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


