package game;

import game.data.GameStorage;
import game.data.TextureFactory;
import game.interactor.World;
import menu.inputData.InitializeGameData;

/**
 * Generates a sample world and saves it for testing.
 */
public class FakeWorld {

    public static void main(String[] args) {
        GameStorage storage = new GameStorage();

        World world = new World(
                storage,
                new TextureFactory()
        );

        InitializeGameData data = new InitializeGameData(
                false, "", 100L, "samplePlayer"
        );

        world.initialize(data);
        world.addPlayer("player2");

        storage.saveGame("fakeworld", world);
    }
}