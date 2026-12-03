package game.serverAccess;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import game.interactor.World;
import game.interactor.inputData.WorldState;

import java.util.Map;

class ServerReceiverData {
    //dummy impl
    private String data;

    ServerReceiverData(String message){
        data = message;
    }

    public String getData() {
        return data;
    }

    public WorldState deserialize() {
        ObjectMapper mapper = new ObjectMapper();
        try {
            Map<String, String> receivedMap = mapper.readValue(data, new TypeReference<Map<String, String>>() {
            });
            return new WorldState(receivedMap);
        } catch (Exception e) {
            throw new RuntimeException("Error in handling incoming message", e);
        }
    }
}

