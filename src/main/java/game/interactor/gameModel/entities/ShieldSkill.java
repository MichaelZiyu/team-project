package game.interactor.gameModel.entities;

import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.interactor.gameModel.entityStates.ParryState;
import game.interactor.gameModel.entityStates.ShieldState;
import game.settings.GameSettings;

/**
 * The skill of holding up a shield: it turns attacks back at first, then only takes some of their
 * damage, until it is lowered or gets too heavy. Then it cannot be raised for a while.
 */
final class ShieldSkill {

    private static final String POSE = "shield";

    private final EntityStateMachine user;

    /** What the raised shield does; null while it is not raised. */
    private ShieldState shield;
    private ParryState parry;

    private int cooldown;

    ShieldSkill(EntityStateMachine user) {
        this.user = user;
    }

    /**
     * Raises the shield, if the user can act and is not still resting from the last time.
     *
     * @return whether it was raised
     */
    boolean raise() {
        if (shield != null || cooldown > 0 || !user.startPose(POSE)) {
            return false;
        }
        shield = new ShieldState();
        parry = new ParryState();
        user.addStatus(shield);
        user.addStatus(parry);
        return true;
    }

    /** Lowers the shield, if it is raised. */
    void lower() {
        if (shield != null) {
            user.removeStatus(shield);
            user.removeStatus(parry);
            user.endPose();
            shield = null;
            cooldown = GameSettings.SHIELD_COOLDOWN;
        }
    }

    void tick() {
        if (cooldown > 0) {
            cooldown--;
        }
        if (shield != null && shield.isOver()) {
            lower();
        }
    }
}
