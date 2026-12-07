package game.interactor.outputdata.commands;

import game.interactor.gamemodel.DamageType;
import game.interactor.gamemodel.Skin;
import game.interactor.gamemodel.Sound;
import game.interactor.gamemodel.bullets.BulletType;
import game.interactor.gamemodel.entitystates.Grab;
import game.interactor.gamemodel.entitystates.StatusType;
import game.interactor.gamemodel.fixtures.FixtureType;

/**
 * Something that happens to an entity, or because of one. Every computer in the game is told,
 * and each carries out what it decides about.
 */
public sealed interface SystemCommand
    permits HitCommand, KillCommand, StatusCommand, SummonCommand, CutCommand, SoundCommand,
        PlaceCommand, GrabCommand {

  /** Writes the command as text for the server, such as "status,STUN,p2". */
  String format();

  /**
   * Returns the command with one player called by another ID: the server
   * does not know a player by the ID their own computer uses.
   */
  SystemCommand rename(String from, String to);

  /**
   * Reads a command back.
   *
   * @param text a command as {@link #format} writes it
   * @return the command, or null if it is not one
   */
  static SystemCommand parse(String text) {
    String[] parts = text.split(",");
    try {
      return switch (parts[0]) {
        case "hit" -> new HitCommand(
            parts[1],
            parts[2],
            Integer.parseInt(parts[3]),
            Double.parseDouble(parts[4]),
            Double.parseDouble(parts[5]),
            Boolean.parseBoolean(parts[6]),
            parts.length > 8 && !parts[7].equals("NONE")
                ? StatusType.valueOf(parts[7]) : null,
            parts.length > 8 ? Integer.parseInt(parts[8]) : 0,
            parts.length > 9 ? DamageType.valueOf(parts[9]) : DamageType.PHYSICAL);
        case "kill" -> new KillCommand(parts[1], Integer.parseInt(parts[2]));
        case "status" -> new StatusCommand(
            StatusType.valueOf(parts[1]), parts[2], Integer.parseInt(parts[3]));
        case "summon" -> new SummonCommand(
            BulletType.valueOf(parts[1]),
            parts[2],
            Double.parseDouble(parts[3]),
            Double.parseDouble(parts[4]),
            Double.parseDouble(parts[5]),
            Double.parseDouble(parts[6]),
            parts.length > 7 ? Double.parseDouble(parts[7]) : 0,
            parts.length > 8 ? parts[8] : null);
        case "cut" -> new CutCommand(
            parts[1], Double.parseDouble(parts[2]), Double.parseDouble(parts[3]));
        case "sound" -> new SoundCommand(
            Sound.valueOf(parts[1]),
            parts.length > 4 ? Skin.of(parts[4]) : Skin.DEFAULT,
            Double.parseDouble(parts[2]),
            Double.parseDouble(parts[3]));
        case "place" -> new PlaceCommand(
            FixtureType.valueOf(parts[1]),
            Double.parseDouble(parts[2]),
            Double.parseDouble(parts[3]));
        case "grab" -> new GrabCommand(parts[1], parts[2], Grab.valueOf(parts[3]),
            GrabCommand.Phase.valueOf(parts[4]));
        default -> null;
      };
    } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException notCommand) {
      return null;
    }
  }
}
