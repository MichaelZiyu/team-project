package game.interactor.gameModel.entityStates;

import game.interactor.gameModel.core.GameSettings;
import java.util.function.IntFunction;

/** The kinds of statuses, for a computer to put entities under the ones it is told about. */
public enum StatusType {
    STUN(StunState::new, GameSettings.STUN_TICKS),
    PARRY(ParryState::new, GameSettings.PARRY_TICKS),
    SHIELD(ShieldState::new, GameSettings.PARRY_TICKS + GameSettings.SHIELD_TICKS),
    INVINCIBLE(InvincibleState::new, GameSettings.INVINCIBLE_TICKS),
    PURIFY(PurifyState::new, GameSettings.PARRY_REWARD_TICKS),
    BIND(BindState::new, GameSettings.BIND_TICKS),
    DRAIN(DrainState::new, GameSettings.DRAIN_TICKS),
    BURN(BurnState::new, GameSettings.BURN_TICKS),
    SHOCK(ShockState::new, GameSettings.SHOCK_TICKS);

    private final IntFunction<StatusState> constructor;
    private final int defaultTicks;

    StatusType(IntFunction<StatusState> constructor, int defaultTicks) {
        this.constructor = constructor;
        this.defaultTicks = defaultTicks;
    }

    /** Returns a new status of this kind, for as long as this kind usually lasts. */
    public StatusState create() {
        return create(defaultTicks);
    }

    /**
     * Returns a new status of this kind.
     *
     * @param durationTicks how long it lasts
     */
    public StatusState create(int durationTicks) {
        return constructor.apply(durationTicks);
    }

    /** Returns how long a status of this kind usually lasts, in ticks. */
    public int getDefaultTicks() {
        return defaultTicks;
    }
}
