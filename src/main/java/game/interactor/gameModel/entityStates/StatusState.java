package game.interactor.gameModel.entityStates;

import java.io.Serializable;

/**
 * Something affecting an entity for a while, whatever else it does. Each kind overrides what it
 * changes; by default it changes nothing.
 *
 * <p>A status is either harmful, a negative effect someone put on the entity ({@link
 * #isHarmful}), or not. Being purified ({@link #purifies}) takes every harmful status away, and
 * keeps new ones off, for as long as it lasts.
 *
 * <p><b>Only negative effects that may be purified are declared harmful.</b> The game's own
 * restrictions, such as being held still behind a raised shield, are not harmful and are never
 * purified. A negative effect that must hold whatever happens, which the game may want some day,
 * must therefore not be made a harmful status: declare it as a status that is not harmful, or
 * enforce it some other way, so that purifying cannot lift it.
 */
public abstract class StatusState implements Serializable {
    private static final long serialVersionUID = 1L;

    private int remainingTicks;

    protected StatusState(int durationTicks) {
        this.remainingTicks = durationTicks;
    }

    /**
     * Makes the status last longer, or shorter, from now: what is left of it times a factor.
     *
     * @param factor how many times as long it lasts; 2 for twice as long
     */
    public final void lengthen(double factor) {
        remainingTicks = (int) Math.round(remainingTicks * factor);
    }

    final void tick() {
        remainingTicks--;
    }

    public final boolean isOver() {
        return remainingTicks <= 0;
    }

    /**
     * Returns whether this is a negative effect that someone put on the entity, which purifying
     * takes away. See the class comment before declaring one.
     */
    public boolean isHarmful() {
        return false;
    }

    /** Returns whether the entity is purified: no harmful status can stay on it. */
    public boolean purifies() {
        return false;
    }

    /** Returns whether the entity cannot raise its shield, nor parry with one already raised. */
    public boolean preventsShielding() {
        return false;
    }

    /** Returns how much hp the entity loses each tick, which may be a part of one. */
    public double getHpLossPerTick() {
        return 0;
    }

    /** Returns whether the entity cannot walk or jump. */
    public boolean preventsMoving() {
        return false;
    }

    /**
     * Returns which way the entity is driven to run, whatever it is asked to do; null if it is
     * not. Asked once a tick.
     *
     * @param facing the way the entity faces
     * @return how much it runs across, 1 for right, and up or down, -1 for up
     */
    public int[] drive(Direction facing) {
        return null;
    }

    /** Returns how many times as fast as usual the entity runs. */
    public double getRunningBoost() {
        return 1;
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
