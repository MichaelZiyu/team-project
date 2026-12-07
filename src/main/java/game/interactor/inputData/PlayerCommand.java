package game.interactor.inputdata;

import java.util.Map;

/** Maps case-sensitive signed key names to domain commands. */
public class PlayerCommand {

  /** Movement start/stop commands, including the run modifier. */
  public enum MovementCommandType implements CommandType {
    // character movements
    MOVE_FORWARD,
    CANCEL_FORWARD,
    MOVE_BACKWARD,
    CANCEL_BACKWARD,
    MOVE_LEFT,
    CANCEL_LEFT,
    MOVE_RIGHT,
    CANCEL_RIGHT,
    RUN,
    CANCEL_RUN,
  }

  /**
   * The number keys 1 to 9: alone, each uses the item in its hotbar slot; with a weapon key
   * held, each takes up that kind's weapon of its number.
   */
  public enum SlotCommandType implements CommandType {
    SELECT_SLOT_1,
    SELECT_SLOT_2,
    SELECT_SLOT_3,
    SELECT_SLOT_4,
    SELECT_SLOT_5,
    SELECT_SLOT_6,
    SELECT_SLOT_7,
    SELECT_SLOT_8,
    SELECT_SLOT_9;

    /** Returns the slot, or the weapon, of this number, from 0 (the first). */
    public int slot() {
      return ordinal();
    }
  }

  /** The weapon keys, pressed and let go of: Q for the ranged weapon, E for the melee one. */
  public enum WeaponKeyCommandType implements CommandType {
    RANGED,
    CANCEL_RANGED,
    MELEE,
    CANCEL_MELEE;

    /** Returns whether the key is pressed, rather than let go of. */
    public boolean pressed() {
      return this == RANGED || this == MELEE;
    }

    /** Returns whether the key is the ranged weapon's. */
    public boolean ranged() {
      return this == RANGED || this == CANCEL_RANGED;
    }
  }

  /** Interaction and lifecycle commands, with NULL representing an unmapped input. */
  public enum OtherCommandType implements CommandType {

    // character interaction: using what is near, such as lighting a save point
    INTERACT,
    CANCEL_INTERACT,
    ATTACK,
    CANCEL_ATTACK,
    TRANSFORM,
    SHIELD,
    CANCEL_SHIELD,
    JUMP,

    EXIT,

    // back to life, after dying
    RESPAWN,

    // the in-game menu, which the outer application shows
    MENU,

    // a map of the world, which the outer application shows
    MAP,

    // showing or hiding information about the game, such as where the player is
    TOGGLE_INFO,
    CANCEL_TOGGLE_INFO,

    // invalid command
    NULL
  }

  private static final Map<String, CommandType> COMMAND_MAP = Map.ofEntries(
      Map.entry("+w", MovementCommandType.MOVE_FORWARD),
      Map.entry("-w", MovementCommandType.CANCEL_FORWARD),
      Map.entry("+s", MovementCommandType.MOVE_BACKWARD),
      Map.entry("-s", MovementCommandType.CANCEL_BACKWARD),
      Map.entry("+a", MovementCommandType.MOVE_LEFT),
      Map.entry("-a", MovementCommandType.CANCEL_LEFT),
      Map.entry("+d", MovementCommandType.MOVE_RIGHT),
      Map.entry("-d", MovementCommandType.CANCEL_RIGHT),
      Map.entry("+shift", MovementCommandType.RUN),
      Map.entry("-shift", MovementCommandType.CANCEL_RUN),
      Map.entry("+j", OtherCommandType.ATTACK),
      Map.entry("-j", OtherCommandType.CANCEL_ATTACK),
      Map.entry("+z", OtherCommandType.TRANSFORM),
      Map.entry("+k", OtherCommandType.SHIELD),
      Map.entry("-k", OtherCommandType.CANCEL_SHIELD),
      Map.entry("+space", OtherCommandType.JUMP),
      Map.entry("+f", OtherCommandType.INTERACT),
      Map.entry("-f", OtherCommandType.CANCEL_INTERACT),
      Map.entry("+t", OtherCommandType.TOGGLE_INFO),
      Map.entry("-t", OtherCommandType.CANCEL_TOGGLE_INFO),
      Map.entry("+esc", OtherCommandType.MENU),
      Map.entry("+m", OtherCommandType.MAP),
      Map.entry("+1", SlotCommandType.SELECT_SLOT_1),
      Map.entry("+2", SlotCommandType.SELECT_SLOT_2),
      Map.entry("+3", SlotCommandType.SELECT_SLOT_3),
      Map.entry("+4", SlotCommandType.SELECT_SLOT_4),
      Map.entry("+5", SlotCommandType.SELECT_SLOT_5),
      Map.entry("+6", SlotCommandType.SELECT_SLOT_6),
      Map.entry("+7", SlotCommandType.SELECT_SLOT_7),
      Map.entry("+8", SlotCommandType.SELECT_SLOT_8),
      Map.entry("+9", SlotCommandType.SELECT_SLOT_9),
      Map.entry("+q", WeaponKeyCommandType.RANGED),
      Map.entry("-q", WeaponKeyCommandType.CANCEL_RANGED),
      Map.entry("+e", WeaponKeyCommandType.MELEE),
      Map.entry("-e", WeaponKeyCommandType.CANCEL_MELEE)
  );

  /** Looks up an exact signed key name such as +w. Unmapped names return OtherCommandType.NULL. */
  public static CommandType getCommand(String command) {
    CommandType playerCommand = COMMAND_MAP.get(command);
    if (playerCommand != null) {
      return playerCommand;
    }
    return OtherCommandType.NULL;
  }
}
