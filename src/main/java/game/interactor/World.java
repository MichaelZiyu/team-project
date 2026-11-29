package game.interactor;

import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.scene.*;
import game.interactor.inputBoundaries.*;
import game.interactor.inputData.CommandType;
import game.interactor.inputData.PlayerCommand;
import game.interactor.inputData.WorldState;
import game.interactor.outputData.RenderableData;
import menu.inputData.InitializeGameData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Represents the local game world and manages its lifecycle.
 *
 * Responsible for coordinating scene updates, dispatching player
 * commands, synchronizing world states, and providing renderable
 * snapshots.
 */
public class World implements GameWorldBoundary {

    /**
     * Scenes that constitute the game world, in update order.
     */
    private final List<Scene> sceneList = List.of(
            new Filter(),
            new Entities(),
            new GameMap()
    );

    /**
     * The player controlled by the local user.
     */
    private Player player;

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
     * The actions are bound to the local player instance during world
     * initialization, which is currently unimplemented. This mapping is used exclusively for local player
     * command handling and does not affect remote players.
     */
    private final Map<PlayerCommand.MovementCommandType, Runnable>
            movementCommands = new HashMap<>();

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
     * Captures the current renderable state of the game world.
     *
     * @return null while snapshot collection remains unimplemented
     */
    @Override
    public RenderableData getSnapshot() {
        // TODO: Collect renderable data from the scenes.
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
    public void handleLocalPlayerCommand(CommandType command) {
        if (command instanceof PlayerCommand.MovementCommandType movement) {
            movementCommands.get(movement).run();
        } else if (command instanceof PlayerCommand.OtherCommandType other) {
            switch (other) {
                case EXIT -> this.end = true;
            }
        }
    }

    /**
     * Initializes the game world using the provided initialization data.
     *
     * @param data the data required to initialize the game session
     */
    @Override
    public void initialize(InitializeGameData data) {
        // TODO: Initialize scenes and players.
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
