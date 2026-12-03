package game.interactor;

import game.data.GamePersistenceBoundary;
import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.scene.*;
import game.interactor.gameModel.systems.EntitySystem;
import game.interactor.gameModel.systems.PhysicsSystem;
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
     * All scenes are updated sequentially.
     */
    @Override
    public void tick() {
        entities().bindInteractionSystems();
        PhysicsSystem.tick();
        for (Scene scene : sceneList) {
            scene.tick(this);
        }
        EntitySystem.tick();
    }

    /**
     * Synchronizes the local game world with an external world state.
     *
     * @param state the received world state
     */
    @Override
    public void synchronize(WorldState state) {
        // TODO: Apply the received world state.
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
        entities().bindInteractionSystems();
        if (command instanceof PlayerCommand.MovementCommandType movement) {
            movementCommands.get(movement).run();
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
                    GameSettings.FRAME_WIDTH,
                    GameSettings.FRAME_HEIGHT
            );

            filter.initialize(map.ground());
            // Cave runtime references are transient; reconnect them to this loaded world.
            this.sceneList = new ArrayList<>(sceneList);
            for (int i = 0; i < sceneList.size(); i++) {
                if (sceneList.get(i) instanceof Caves) {
                    sceneList.set(i, new Caves(map.terrain(), textureLoader, () -> player,
                            GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT));
                }
            }

        } else {
            this.seed = data.seed();
            // The map's terrain is lit by the filter's sun and weather, and the weather's rain
            // and snow land on the map's terrain.
            Filter filter = new Filter();
            GameMap map = new GameMap(data.seed(), textureLoader, filter::terrainLight, filter,
                    GameSettings.FRAME_WIDTH, GameSettings.FRAME_HEIGHT);
            filter.initialize(map.ground());

            Entities characters = new Entities();
            characters.standAmong(map);

            // Caves are drawn last, over the other scenes.
            Caves caves = new Caves(
                    map.terrain(),
                    textureLoader,
                    () -> player,
                    GameSettings.FRAME_WIDTH,
                    GameSettings.FRAME_HEIGHT
            );
            this.sceneList = List.of(
                    caves,
                    filter,
                    characters,
                    map
            );
            this.player = addPlayer(data.playerId());
            playerRegistry.put(data.playerId(), player);
        }
        this.end = false;

        initializeMovementCommands();
        loadTexture();
        entities().bindInteractionSystems();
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
}

//TODO initialize transient
