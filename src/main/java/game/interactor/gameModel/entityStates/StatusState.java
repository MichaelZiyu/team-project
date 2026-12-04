package game.interactor.gameModel.entityStates;

import java.io.Serializable;

/**
 * Something affecting an entity for a while, whatever else it does. Each kind overrides what it
 * changes; by default it changes nothing.
 */
public abstract class StatusState implements Serializable {
    private static final long serialVersionUID = 1L;

    private int remainingTicks;

    protected StatusState(int durationTicks) {
        this.remainingTicks = durationTicks;
    }

    final void tick() {
        remainingTicks--;
    }

    public final boolean isOver() {
        return remainingTicks <= 0;
    }

    /** Returns whether the entity cannot walk or jump. */
    public boolean preventsMoving() {
        return false;
    }

    /** Returns whether the entity cannot attack, use items or use skills. */
    public boolean preventsActing() {
        return false;
    }

    /** Returns whether attacks do nothing to the entity and stun whoever makes them. */
    public boolean parries() {
        return false;
    }

    /** Returns whether attacks do nothing to the entity. */
    public boolean preventsHarm() {
        return false;
    }

    /** Returns how much of the damage done to the entity gets through, from 0 to 1. */
    public double getDamageShare() {
        return 1;
    }

    /**
     * Returns the texture folder of the effect seen over the entity, which still looks as it does
     * otherwise; null for none. {@link game.interactor.gameModel.scene.StatusEffects} says how
     * the effect's transparent images fit the entity.
     */
    public String getTexturePath() {
        return null;
    }
}
