package game.interactor.gameModel.systems;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.entityStates.AttackState;
import game.interactor.inputData.PlayerCommand;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Reconstructed regression coverage for the player attack entry point. */
class AttackIntegrationTest {
    @Test
    void playerAttackStopsMovementThenResumesHeldDirection() {
        Player player = new Player("attack-test", new TextureFactory());
        player.loadTexture();
        player.startMovingRight();
        assertEquals(PlayerCommand.OtherCommandType.ATTACK, PlayerCommand.getCommand("+j"));
        assertTrue(player.attack());
        assertFalse(player.attack());
        double[] before = player.getLocation().clone();
        for (int tick = 0; tick < AttackState.DURATION_TICKS; tick++) {
            assertTrue(player.getStateMachine().isAttacking());
            assertEquals(0, player.getStateMachine().getHorizontalDirection());
            player.tick();
        }
        assertArrayEquals(before, player.getLocation());
        assertFalse(player.getStateMachine().isAttacking());
        assertEquals(1, player.getStateMachine().getHorizontalDirection());
        player.tick();
        assertNotEquals(before[0], player.getLocation()[0]);
    }
}
