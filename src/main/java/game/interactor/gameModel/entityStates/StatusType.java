package game.interactor.gameModel.entityStates;

import java.util.function.Supplier;

/** The kinds of statuses, for a computer to put entities under the ones it is told about. */
public enum StatusType {
    STUN(StunState::new),
    PARRY(ParryState::new),
    SHIELD(ShieldState::new),
    INVINCIBLE(InvincibleState::new);

    private final Supplier<StatusState> constructor;

    StatusType(Supplier<StatusState> constructor) {
        this.constructor = constructor;
    }

    public StatusState create() {
        return constructor.get();
    }
}
