package game.interactor.outputData.commands;

import game.interactor.gameModel.bullets.BulletType;

/**
 * An entity summons a bullet.
 *
 * @param bullet the kind of bullet
 * @param ownerId the ID of the entity
 * @param x where its middle appears, in world pixels
 * @param y where its middle appears, in world pixels
 * @param directionX how much of the way it flies is to the right, from -1 to 1
 * @param directionY how much of the way it flies is up, from -1 to 1
 */
public record SummonCommand(
        BulletType bullet, String ownerId, double x, double y,
        double directionX, double directionY)
        implements SystemCommand {

    @Override
    public String format() {
        return "summon," + bullet + "," + ownerId + "," + x + "," + y
                + "," + directionX + "," + directionY;
    }

    @Override
    public SummonCommand rename(String from, String to) {
        return ownerId.equals(from)
                ? new SummonCommand(bullet, to, x, y, directionX, directionY)
                : this;
    }
}
