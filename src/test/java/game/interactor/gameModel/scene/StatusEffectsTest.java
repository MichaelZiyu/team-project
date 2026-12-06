package game.interactor.gamemodel.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;

import game.data.TextureFactory;
import game.interactor.gamemodel.entities.Player;
import game.interactor.gamemodel.entitystates.NegativeStatus;
import game.interactor.gamemodel.entitystates.StatusType;
import game.interactor.gamemodel.systems.InteractiveSystem;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class StatusEffectsTest {

  private final Player player = new Player("me", new TextureFactory());
  private final StatusEffects effects =
      new StatusEffects(() -> List.of(player), new TextureFactory());

  /** Another status that can be seen. */
  private static final class Dizzy extends NegativeStatus {
    Dizzy() {
      super(10);
    }

    @Override
    public String getTexturePath() {
      return "textures/status/stun";
    }
  }

  @AfterEach
  void forgetEveryone() {
    InteractiveSystem.reset();
  }

  private int countEffects() {
    return effects.getRenderableLayers(0, 0, List.of()).getFirst().items().size();
  }

  @Test
  void everyStatusIsSeenAtOnceOverTheEntityAsItIs() {
    assertEquals(0, countEffects());
    player.addStatus(StatusType.STUN.create());
    player.addStatus(new Dizzy());
    player.addStatus(StatusType.SHIELD.create());
    assertEquals(2, countEffects(), "a shield has no effect of its own");
    assertEquals("rest", player.getStateMachine().getAnimationName());

    player.addStatus(StatusType.STUN.create());
    assertEquals(2, countEffects(), "stunned for longer, not twice");
  }
}
