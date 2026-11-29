package game.interactor;

import common.Registry;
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

public class World implements GameWorldBoundary {

    private List<Scene> sceneList = List.of(
            new Filter(),
            new Entities(),
            new GameMap()
    );

    private Player player;

    private Map<String, Player> playerRegistry = new HashMap<>();

    private boolean end = false;

    private static Registry<PlayerCommand.MovementCommandType, Runnable> MOVEMENT_COMMAND_REGISTRY =
            new Registry<>();


    @Override
    public void tick() {
        for (Scene scene : sceneList) {
            scene.tick(this);
        }
    }

    @Override
    public void synchronize(WorldState state) {

    }

    @Override
    public RenderableData getSnapshot() {
        return null;
    }

    @Override
    public void handleLocalPlayerCommand(CommandType command) {
        if (command instanceof PlayerCommand.MovementCommandType) {
            MOVEMENT_COMMAND_REGISTRY.get((PlayerCommand.MovementCommandType) command).run();
        } else if (command instanceof PlayerCommand.OtherCommandType) {
            switch ((PlayerCommand.OtherCommandType) command) {
                case EXIT -> this.end = true;
            }
        }
    }

    @Override
    public void initialize(InitializeGameData data) {

    }

    @Override
    public boolean isEnd() {
        return end;
    }



}
