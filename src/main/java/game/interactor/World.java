package game.interactor;

import game.data.GamePersistenceBoundary;
import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.daynight.SunPosition;
import game.interactor.gameModel.Inventory;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.Mob;
import game.interactor.gameModel.entities.MobGenerator;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.entities.RemotePlayer;
import game.interactor.gameModel.weather.Weather;
import game.interactor.gameModel.weather.WeatherLayer;
import game.interactor.gameModel.scene.*;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.inputBoundaries.*;
import game.interactor.inputData.CommandType;
import game.interactor.inputData.PlayerCommand;
import game.interactor.inputData.WorldState;
import game.interactor.outputData.RenderableData;
import game.settings.GameSettings;
import menu.inputData.InitializeGameData;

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

    /**
     * Maps player IDs to their corresponding player instances.
     */
    private final Map<String, Player> playerRegistry = new HashMap<>();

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

    /** Removes entities that died, and adds newly generated mobs. */
    private void updateEntities() {
        Entities characters = entities();
        for (Entity entity : characters.getEntities()) {
            entity.updateDead();
            // Nothing happens to dead players yet.
            if (entity.isDead() && !(entity instanceof Player)) {
                characters.removeEntity(entity);
            }
        }
        for (Mob mob : MobGenerator.tick(
                player, characters.getEntities(), isNight(), textureLoader)) {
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
        Map<String, WorldState.PlayerState> others = new HashMap<>();
        state.getState().forEach((id, value) -> {
            WorldState.PlayerState read =
                    value instanceof String text ? WorldState.parse(text) : null;
            if (read != null) {
                others.put(id, read);
            }
        });

        // Players no longer listed have left.
        playerRegistry.values().removeIf(other -> {
            boolean left = other instanceof RemotePlayer && !others.containsKey(other.getId());
            if (left) {
                entities().removeEntity(other);
            }
            return left;
        });

        others.forEach((id, read) -> {
            if (player != null && id.equals(player.getId())) {
                return;
            }
            Player other = playerRegistry.get(id);
            if (!(other instanceof RemotePlayer)) {
                other = addRemotePlayer(id);
            }
            RemotePlayer remote = (RemotePlayer) other;
            remote.moveTo(read.x(), read.y());
            remote.show(read.animation());
            if (read.hp() != null) {
                remote.getStats().setHp(read.hp());
            }
        });

        InteractiveSystem.execute(state.getCommands());
    }

    /**
     * Returns the local player's state, and what happened to any player in
     * the last tick, to tell the others. Other players' states are left out:
     * their own computers tell the others about them.
     */
    @Override
    public WorldState getLocalState() {
        WorldState state = new WorldState();
        state.addEntity(player);
        state.addCommands(InteractiveSystem.getCommands());
        return state;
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

    /** Adds another player, moved by their own computer, to the world. */
    private RemotePlayer addRemotePlayer(String id) {
        RemotePlayer other = new RemotePlayer(id, textureLoader);
        other.loadTexture();
        entities().addEntity(other);
        playerRegistry.put(id, other);
        return other;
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
            player.getInventory().selectSlot(slot.slot());
        } else if (command instanceof PlayerCommand.OtherCommandType other) {
            switch (other) {
                case ATTACK -> player.attack();
                case EXIT -> this.end = true;
            }
        }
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
        if (data.load()) {
            World world = gameLoader.loadGame(data.filename());

            this.player = world.player;
            this.sceneList = world.sceneList;
            this.seed = world.seed;

            this.playerRegistry.clear();
            this.playerRegistry.putAll(world.playerRegistry);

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
            entities().startInteracting();
            // Cave runtime references are transient; reconnect them to this loaded world.
            this.sceneList = new ArrayList<>(sceneList);
            for (int i = 0; i < sceneList.size(); i++) {
                if (sceneList.get(i) instanceof Caves) {
                    sceneList.set(i, new Caves(map.terrain(), textureLoader, () -> player,
                            GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT));
                }
            }
            sceneList.removeIf(EntityStatsBars.class::isInstance);
            sceneList.addFirst(new EntityStatsBars(this::entitiesInView));
            sceneList.removeIf(Hotbar.class::isInstance);
            sceneList.addFirst(newHotbar());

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

            // Caves are drawn over the world, the statistics over them, and the hotbar over
            // everything.
            Caves caves = new Caves(
                    map.terrain(),
                    textureLoader,
                    () -> player,
                    GameSettings.FRAME_WIDTH,
                    GameSettings.FRAME_HEIGHT
            );
            this.sceneList = List.of(
                    newHotbar(),
                    new EntityStatsBars(this::entitiesInView),
                    caves,
                    filter,
                    characters,
                    map
            );
            this.player = addPlayer(data.playerId());
            playerRegistry.put(data.playerId(), player);
        }
        InteractiveSystem.setPlayer(player);
        this.end = false;

        initializeMovementCommands();
        loadTexture();
    }

    /** Makes the hotbar, showing the local player's inventory over the whole view. */
    private Hotbar newHotbar() {
        return new Hotbar(() -> player.getInventory(), textureLoader,
                GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT);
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
        double[] location = player.getLocation();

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

        return new RenderableData(
                location[0],
                location[1],
                layers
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
    public void setTextureLoader(LoadTextureBoundary loader) {
        this.textureLoader = loader;
    }
    @Override
    public void setGameLoader(GamePersistenceBoundary loader) {
        this.gameLoader = loader;
    }

    @Override
    public WorldState getWorldState() {
        WorldState state = new WorldState();
        for (Player each : playerRegistry.values()) {
            state.addEntity(each);
        }
        return state;
    }
}


