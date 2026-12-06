package game.serveraccess;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import game.interactor.inputdata.WorldState;

/** A world's state, to be sent to the server. */
public class ServerSenderData {
  private WorldState worldState;

  /**
   * Wraps a state.
   *
   * @param state the state
   */
  public ServerSenderData(WorldState state) {
    worldState = state;
  }

  /**
   * Returns the state as JSON.
   *
   * @return the JSON text
   * @throws JsonProcessingException if the state cannot be written
   */
  public String toJson() throws JsonProcessingException {
    ObjectMapper mapper = new ObjectMapper();
    return mapper.writeValueAsString(worldState.getState());
  }
}
