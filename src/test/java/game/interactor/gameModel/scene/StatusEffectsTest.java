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
import game.settings.GameSettings;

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
    player.addStatus(StatusType.STUN.create(GameSettings.PARRY_STUN_TICKS));
    player.addStatus(new Dizzy());
    player.addStatus(StatusType.SHIELD.create(GameSettings.SHIELD_TICKS));
    assertEquals(3, countEffects(), "a shield's dome round them too");
    assertEquals("rest", player.getStateMachine().getAnimationName());

    player.addStatus(StatusType.STUN.create(GameSettings.PARRY_STUN_TICKS));
    assertEquals(3, countEffects(), "stunned for longer, not twice");
  }
}
