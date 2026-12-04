package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import game.data.TextureFactory;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.interactor.inputData.WorldState;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WorldStateFormatTest {

  @Test
  void anEntitysStateIsItsPositionAnimationHpAndKind() {
    Player player = new Player("me", new TextureFactory());
    player.setLocation(1.0, 130.5);
    player.startMovingLeft();
    player.getStats().takeDamage(3);

    WorldState state = new WorldState();
    state.addEntity(player);

    assertEquals(Map.of("me", "1.0-130.5,moveleft,17,PLAYER,level-0-0"), state.getState());
  }

  @Test
  void aStateReadsBackEvenWithNegativeCoordinates() {
    assertEquals(
        new WorldState.EntityState(-12.5, -3.0, "rest", 17, EntityType.ZOMBIE, null, "empty", 0, 0),
        WorldState.parse(WorldState.format(-12.5, -3.0, "rest", 17, EntityType.ZOMBIE)));
  }

  @Test
  void aStateOfAMobInTheAirSaysHowHigh() {
    assertEquals(
        new WorldState.EntityState(-12.5, -3.0, "moveleft", 5, EntityType.ZOMBIE, 13.2, "empty", 0, 0),
        WorldState.parse("-12.5--3.0,moveleft,5,ZOMBIE,13.2"));
    assertNull(WorldState.parse("1.0-130.5,moveleft,5,ZOMBIE,high"));
  }

  @Test
  void aStateFromAnOlderVersionIsAPlayerWithoutHp() {
    assertEquals(
        new WorldState.EntityState(1.0, 130.5, "moveleft", null, EntityType.PLAYER, null, "empty", 0, 0),
        WorldState.parse("1.0-130.5,moveleft"));
  }

  @Test
  void somethingThatIsNotAStateReadsAsNothing() {
    assertNull(WorldState.parse("hello"));
    assertNull(WorldState.parse("1.0-130.5,moveleft,99999999999"));
    assertNull(WorldState.parse("1.0-130.5,moveleft,17,DRAGON"));
    assertNull(WorldState.parse(null));
  }

  @Test
  void theStateMachineNamesAndShowsAnAnimation() {
    EntityStateMachine machine = new EntityStateMachine(new TextureFactory());
    assertEquals("rest", machine.getAnimationName());
    machine.setState("movebackward");
    assertEquals("movebackward", machine.getAnimationName());
    assertEquals(1, machine.getVerticalDirection());
    machine.setState("moveright");
    assertEquals("moveright", machine.getAnimationName());
    assertEquals(0, machine.getVerticalDirection(), "only one way at a time");
    machine.setState("rest");
    assertEquals("rest", machine.getAnimationName());
    machine.setState("dancing");
    assertEquals("rest", machine.getAnimationName(), "an unknown animation is standing still");
  }
}
