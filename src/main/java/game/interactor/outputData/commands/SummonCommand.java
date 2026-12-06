package game.interactor.outputData.commands;

import game.interactor.gameModel.combat.bullets.BulletType;

/**
 * An entity summons a bullet.
 *
 * @param bullet the kind of bullet
 * @param ownerId the ID of the entity
 * @param x where its middle appears, as drawn, in world pixels
 * @param y where its middle appears, as drawn, in world pixels
 * @param directionX how much of the way it flies is to the right, from -1 to 1
 * @param directionY how much of the way it flies is up, from -1 to 1
 * @param range how far it flies before it is gone, in pixels; 0 for as far as its kind does
 * @param targetId the ID of whom it homes in on, if its kind does; null for nobody
 */
public record SummonCommand(
        BulletType bullet, String ownerId, double x, double y,
        double directionX, double directionY, double range, String targetId)
        implements SystemCommand {

    /** A bullet that homes in on nobody. */
    public SummonCommand(
            BulletType bullet, String ownerId, double x, double y,
            double directionX, double directionY, double range) {
        this(bullet, ownerId, x, y, directionX, directionY, range, null);
    }

    /** A bullet that flies as far as its kind does. */
    public SummonCommand(
            BulletType bullet, String ownerId, double x, double y,
            double directionX, double directionY) {
        this(bullet, ownerId, x, y, directionX, directionY, 0, null);
    }

    @Override
    public String format() {
        String text = "summon," + bullet + "," + ownerId + "," + x + "," + y
                + "," + directionX + "," + directionY;
        if (targetId != null) {
            return text + "," + range + "," + targetId;
        }
        // Left off when it is the usual one, as older versions write it.
        return range == 0 ? text : text + "," + range;
    }

    @Override
    public SummonCommand rename(String from, String to) {
        return new SummonCommand(bullet, ownerId.equals(from) ? to : ownerId, x, y,
                directionX, directionY, range, from.equals(targetId) ? to : targetId);
    }
}
