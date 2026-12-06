package game.interactor.outputData.commands;

import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.entityStates.StatusType;

/**
 * An attack hits an entity.
 *
 * @param targetId the ID of the entity it hits
 * @param attackerId the ID of the entity attacking
 * @param damage how much hp it takes away
 * @param knockbackX how far it knocks the target to the right, in pixels
 * @param knockbackY how far it knocks the target up, in pixels
 * @param launch whether it throws the target into the air
 * @param inflicts the status it puts the target under if it lands in full, not parried nor
 *     blocked by a shield; null for none
 * @param inflictTicks how long that status lasts
 * @param type what kind of harm it does, which decides what resists it
 */
public record HitCommand(
        String targetId, String attackerId, int damage,
        double knockbackX, double knockbackY, boolean launch,
        StatusType inflicts, int inflictTicks, DamageType type) implements SystemCommand {

    /** A physical attack. */
    public HitCommand(
            String targetId, String attackerId, int damage,
            double knockbackX, double knockbackY, boolean launch,
            StatusType inflicts, int inflictTicks) {
        this(targetId, attackerId, damage, knockbackX, knockbackY, launch,
                inflicts, inflictTicks, DamageType.PHYSICAL);
    }

    /** A physical attack that puts the target under no status. */
    public HitCommand(
            String targetId, String attackerId, int damage,
            double knockbackX, double knockbackY, boolean launch) {
        this(targetId, attackerId, damage, knockbackX, knockbackY, launch, null, 0);
    }

    @Override
    public String format() {
        String text = "hit," + targetId + "," + attackerId + "," + damage
                + "," + knockbackX + "," + knockbackY + "," + launch;
        // Left off when there is none, as older versions write it.
        if (type != DamageType.PHYSICAL) {
            return text + "," + (inflicts == null ? "NONE" : inflicts) + "," + inflictTicks
                    + "," + type;
        }
        return inflicts == null ? text : text + "," + inflicts + "," + inflictTicks;
    }

    /** Returns the same hit, doing another kind of harm. */
    public HitCommand as(DamageType kind) {
        return new HitCommand(targetId, attackerId, damage, knockbackX, knockbackY, launch,
                inflicts, inflictTicks, kind);
    }

    @Override
    public HitCommand rename(String from, String to) {
        return new HitCommand(
                targetId.equals(from) ? to : targetId,
                attackerId.equals(from) ? to : attackerId,
                damage, knockbackX, knockbackY, launch, inflicts, inflictTicks, type);
    }
}
