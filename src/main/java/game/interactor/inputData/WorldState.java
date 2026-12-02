package game.interactor.inputData;

import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.EntityObject;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** World synchronization payload mapping entity IDs to their location data. */
public class WorldState {

    /**
     * data map that store data to be synchornized, formatted as:
     *  Stringplayerid: String for location and state
     *
     * e.g.:
     *  player1:1.0-130.5,moveleft
     */
    private Map<String, String> dataMap = new HashMap<>();

    public WorldState(Map<String, Object> map) {
        this.dataMap = new HashMap<>();
        map.forEach((key, value) ->
                this.dataMap.put(key, (String) value));
    }

    public void addEntity(Entity entity) {

    }


    public Map<String, Object> getState(){return Map.of();}

}
