package game.interactor.outputData.commands;

import game.interactor.gameModel.bullets.BulletType;

/**
 * An entity summons a bullet, which flies off from it.
 *
 * @param bullet the kind of bullet
 * @param ownerId the ID of the entity
 * @param directionX how much of the way it flies is to the right, from -1 to 1
 * @param directionY how much of the way it flies is up, from -1 to 1
 */
public record SummonCommand(
        BulletType bullet, String ownerId, double directionX, double directionY)
        implements SystemCommand {

    @Override
    public String format() {
        return "summon," + bullet + "," + ownerId + "," + directionX + "," + directionY;
    }

    @Override
    public SummonCommand rename(String from, String to) {
        return ownerId.equals(from) ? new SummonCommand(bullet, to, directionX, directionY) : this;
    }
}
