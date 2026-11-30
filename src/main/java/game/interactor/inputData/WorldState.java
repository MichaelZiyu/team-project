package game.interactor.inputData;

import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.EntityObject;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** World synchronization payload mapping entity IDs to their location data. */
public interface WorldState {

    public Map<String, Object> getState();

}
