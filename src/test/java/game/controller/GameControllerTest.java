package game.controller;

import game.interactor.World;
import menu.inputData.InitializeGameData;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

public class GameControllerTest {

    @Test
    public void testControllerRunsAndExitsOnEscape() {
        GameControllerBoundary controller =
                TestControllerFactory.createController("+esc");

        InitializeGameData data =
                new InitializeGameData(false, "", 100L, "samplePlayer");

        controller.initializeGame(data);

        assertTimeoutPreemptively(
                Duration.ofSeconds(2),
                controller::run
        );
    }

    public static void main(String[] args) {
        GameControllerBoundary controller = TestControllerFactory.createController();
        InitializeGameData data =
                new InitializeGameData(false, "", 100L, "samplePlayer");
        controller.initializeGame(data);
        controller.run();
    }
}
