package game.interactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.data.TextureFactory;
import game.interactor.gameModel.Skin;
import game.interactor.gameModel.items.weapons.WeaponKind;
import game.interactor.gameModel.systems.inventorysystem.Wielding;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entities.Player;
import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.interactor.inputData.WorldState;
import game.interactor.outputData.commands.EffectCommand;
import game.interactor.outputData.commands.SoundCommand;
import game.interactor.outputData.commands.SystemCommand;
import game.interactor.gameModel.core.GameSettings;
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

    int hp = GameSettings.PLAYER_HP - 3;
    assertEquals(Map.of("me", "1.0-130.5,moveleft," + hp + ",PLAYER,level-0-0"), state.getState());
  }

  @Test
  void aPlayersStateSaysWhatWeaponsTheyCarryAndWhichIsInHand() {
    Player player = new Player("me", new TextureFactory());
    player.takeStartingItems();
    player.takeUp(WeaponKind.RANGED, 1);
    WorldState state = new WorldState();
    state.addEntity(player);
    WorldState.EntityState read = WorldState.parse((String) state.getState().get("me"));
    assertEquals(new Wielding("staff", "sword", WeaponKind.RANGED), read.wielding());
  }

  @Test
  void aStateReadsBackEvenWithNegativeCoordinates() {
    assertEquals(
        new WorldState.EntityState(-12.5, -3.0, "rest", 17, EntityType.ZOMBIE, null, Wielding.BARE_HANDS, 0, 0, Skin.DEFAULT),
        WorldState.parse(WorldState.format(-12.5, -3.0, "rest", 17, EntityType.ZOMBIE)));
  }

  @Test
  void aStateOfAMobInTheAirSaysHowHigh() {
    assertEquals(
        new WorldState.EntityState(-12.5, -3.0, "moveleft", 5, EntityType.ZOMBIE, 13.2, Wielding.BARE_HANDS, 0, 0, Skin.DEFAULT),
        WorldState.parse("-12.5--3.0,moveleft,5,ZOMBIE,13.2"));
    assertNull(WorldState.parse("1.0-130.5,moveleft,5,ZOMBIE,high"));
  }

  @Test
  void aStateFromAnOlderVersionIsAPlayerWithoutHp() {
    assertEquals(
        new WorldState.EntityState(1.0, 130.5, "moveleft", null, EntityType.PLAYER, null, Wielding.BARE_HANDS, 0, 0, Skin.DEFAULT),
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

  @Test
  void aSkinIsPartOfAPlayersStateOnlyWhenItIsNotTheDefault() {
    Player player = new Player("me", new TextureFactory());
    WorldState plain = new WorldState();
    plain.addEntity(player);
    assertEquals(Skin.DEFAULT, WorldState.parse((String) plain.getState().get("me")).skin());
    assertFalse(((String) plain.getState().get("me")).contains("skin"), "older versions read it");

    player.setSkin(Skin.CLAUDE);
    WorldState dressed = new WorldState();
    dressed.addEntity(player);
    String state = (String) dressed.getState().get("me");
    assertTrue(state.endsWith(",skin-claude"), state);
    assertEquals(Skin.CLAUDE, WorldState.parse(state).skin());
    assertEquals(Skin.DEFAULT, WorldState.parse(state.replace("claude", "unknown")).skin());
  }

  @Test
  void aSoundSaysWhoseSkinMadeIt() {
    SoundCommand sound = new SoundCommand(Sound.SWORD, Skin.GPT, 1.5, -2);
    assertEquals(sound, SystemCommand.parse(sound.format()));
    SoundCommand plain = new SoundCommand(Sound.SWORD, Skin.DEFAULT, 1.5, -2);
    assertEquals(plain, SystemCommand.parse(plain.format()));
    assertEquals(4, plain.format().split(",").length, "as older versions write it");
  }

  @Test
  void anEffectIsReadBackAndFollowsItsMakerRenamed() {
    EffectCommand effect = new EffectCommand("me", "hammer-jumpsplash", 12.5, -3.0);
    assertEquals(effect, SystemCommand.parse(effect.format()));
    assertEquals(new EffectCommand("p2", "hammer-jumpsplash", 12.5, -3.0),
        effect.rename("me", "p2"));
    assertEquals(effect, effect.rename("other", "p2"));
  }
}
