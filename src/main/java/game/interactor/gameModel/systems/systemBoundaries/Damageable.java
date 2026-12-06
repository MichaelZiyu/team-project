package game.interactor.gameModel.systems.systemBoundaries;

import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.entityStates.StatusType;

/**
 * Something hits can hurt. How much a hit does, whether it is parried, blocked or does nothing,
 * it decides for itself; it only says what came of it.
 */
public interface Damageable extends InteractiveEntity {

    /** Returns whether it is alive. */
    boolean isAlive();

    /**
     * Takes a hit.
     *
     * @param damage how much hp the hit takes, before anything it resists
     * @param type what kind of harm it does
     * @param inflicts the status it puts it under, or null for none
     * @param inflictTicks how long that status lasts, in ticks
     * @return what came of it
     */
    HitOutcome takeHit(int damage, DamageType type, StatusType inflicts, int inflictTicks);

    /** Returns how much experience killing it is worth. */
    int getKillExp();
}
