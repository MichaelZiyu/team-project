package game.interactor.outputData.commands;

/**
 * An attack hits an entity.
 *
 * @param targetId the ID of the entity it hits
 * @param attackerId the ID of the entity attacking
 * @param damage how much hp it takes away
 * @param knockbackX how far it knocks the target to the right, in pixels
 * @param knockbackY how far it knocks the target up, in pixels
 * @param launch whether it throws the target into the air
 */
public record HitCommand(
        String targetId, String attackerId, int damage,
        double knockbackX, double knockbackY, boolean launch) implements SystemCommand {

    @Override
    public String format() {
        return "hit," + targetId + "," + attackerId + "," + damage
                + "," + knockbackX + "," + knockbackY + "," + launch;
    }

    @Override
    public HitCommand rename(String from, String to) {
        return new HitCommand(
                targetId.equals(from) ? to : targetId,
                attackerId.equals(from) ? to : attackerId,
                damage, knockbackX, knockbackY, launch);
    }
}
