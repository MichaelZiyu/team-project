package game.interactor.outputdata.commands;

import game.interactor.gamemodel.entitystates.Grab;

/**
 * Something happens with a grab, between whoever grabs and whom they grab: each step is decided
 * by the computer that decides about the one it happens to, and told to the others.
 *
 * @param holderId the ID of the entity that grabs
 * @param targetId the ID of the entity it grabs
 * @param grab the kind of grab
 * @param phase what happens
 */
public record GrabCommand(String holderId, String targetId, Grab grab, Phase phase)
    implements SystemCommand {

  /** What happens with a grab. */
  public enum Phase {
    /** It reaches the target, whose computer decides whether it holds them, or is parried. */
    ATTEMPT,
    /** It holds the target: their holder holds on. */
    CAUGHT,
    /** The target broke free: their holder is thrown off. */
    ESCAPED
  }

  /** Returns the same grab, at another step. */
  public GrabCommand at(Phase next) {
    return new GrabCommand(holderId, targetId, grab, next);
  }

  @Override
  public String format() {
    return "grab," + holderId + "," + targetId + "," + grab + "," + phase;
  }

  @Override
  public GrabCommand rename(String from, String to) {
    return new GrabCommand(
        holderId.equals(from) ? to : holderId,
        targetId.equals(from) ? to : targetId,
        grab, phase);
  }
}
