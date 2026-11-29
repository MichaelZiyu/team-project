package game.interactor;

import game.data.GamePersistenceBoundary;
import game.data.LoadTextureBoundary;
import game.interactor.gameModel.Texture;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.scene.*;
import game.interactor.inputBoundaries.*;
import game.interactor.inputData.CommandType;
import game.interactor.inputData.PlayerCommand;
import game.interactor.inputData.WorldState;
import game.interactor.outputData.RenderableData;
import menu.inputData.InitializeGameData;

import java.io.Serializable;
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
    private boolean end = false;

    /**
     * Maps movement commands to actions performed by the local player.
     *
     * Each action resolves the current player at execution time,
     * allowing the player instance to be replaced when a world is loaded.
     */
    private final Map<PlayerCommand.MovementCommandType, Runnable>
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
        for (Scene scene : sceneList) {
            scene.tick(this);
        }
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
        if (command instanceof PlayerCommand.MovementCommandType movement) {
            movementCommands.get(movement).run();
        } else if (command instanceof PlayerCommand.OtherCommandType other) {
            switch (other) {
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

            this.playerRegistry.clear();
            this.playerRegistry.putAll(world.playerRegistry);

        } else {
            player = new Player(data.playerId(), textureLoader);
            this.sceneList = List.of(
                    new Filter(),
                    new Entities(),
                    new GameMap()
            );
            addEntity(player);
            playerRegistry.put(data.playerId(), player);
        }
        this.seed = data.seed();
        this.end = false;

        loadTexture();
    }

    private void addEntity(Entity entity) {
        ((Entities) sceneList.get(1)).addEntity(entity);
    }

    private void loadTexture() {
        player.loadTexture();
    }

    @Override
    public RenderableData getSnapshot() {
        double[] location = player.getLocation();

        Texture animation = player.getTexture();

        // Capture the current frame without sharing mutable playback state.
        Texture frame = new Texture(
                animation.getImage(),
                animation.getWidth(),
                animation.getHeight()
        );

        return new RenderableData(
                location[0],
                location[1],
                List.of(RenderableData.Layer.inWorld(
                        List.of(new RenderableData.RenderableItem(
                                frame,
                                (int) Math.round(location[0]),
                                (int) Math.round(location[1])
                        ))
                ))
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
}
