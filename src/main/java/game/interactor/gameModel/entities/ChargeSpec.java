package game.interactor.gameModel.entities;

/**
 * How an item is charged.
 *
 * @param ticks how many ticks it takes to charge
 * @param walkingShare how much of their usual speed its user walks at meanwhile
 * @param lockRange how far away it aims at an enemy by itself, in pixels; 0 for never
 * @param prefersAir whether it aims at an enemy in the air, such as a flying one, before others
 */
public record ChargeSpec(int ticks, double walkingShare, double lockRange, boolean prefersAir) {
}
