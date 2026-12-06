package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.scene.StatusEffectScene;

import java.io.Serializable;

/**
 * Something affecting an entity for a while, whatever else it does. Each kind overrides what it
 * changes; by default it changes nothing. Every status is one of three sorts:
 *
 * <ul>
 *   <li>{@link NegativeStatus}: harm someone put on the entity, such as a stun, which being
 *       purified ({@link #purifies}) takes away and keeps off;</li>
 *   <li>{@link PositiveStatus}: a boon, such as being invincible;</li>
 *   <li>{@link SystemStatus}: the game's own rules, such as being slowed in water or held still
 *       behind a raised shield, which nothing lifts but the game.</li>
 * </ul>
 *
 * <p>How fast the entity moves is changed by every status together: each adds its {@link
 * #getSpeedBonus share} to one coefficient, which starts at 1.
 */
public abstract sealed class StatusState implements Serializable
        permits NegativeStatus, PositiveStatus, SystemStatus {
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

    /** Returns how many more ticks the status lasts. */
    public final int getRemainingTicks() {
        return remainingTicks;
    }

    public final boolean isOver() {
        return remainingTicks <= 0;
    }

    /** Returns whether this is harm that someone put on the entity, which purifying takes away. */
    public abstract boolean isHarmful();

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

    /**
     * Returns how much faster the entity moves, as a share of its usual speed, added to every
     * other status's: 0.5 for half as fast again, -0.3 for 30% slower.
     */
    public double getSpeedBonus() {
        return 0;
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
     * otherwise; null for none. {@link StatusEffectScene} says how
     * the effect's transparent images fit the entity.
     */
    public String getTexturePath() {
        return null;
    }
}
