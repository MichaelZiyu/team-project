package game.interactor.gameModel.entities;

import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.interactor.gameModel.entityStates.ParryState;
import game.interactor.gameModel.entityStates.ShieldState;
import game.interactor.gameModel.core.GameSettings;

/**
 * The skill of holding up a shield: it turns attacks back at first, then only takes some of their
 * damage, until it is lowered or gets too heavy. Then it cannot be raised for a while. It can be
 * raised at any time otherwise, even in the middle of an attack.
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
     * Raises the shield, ending any attack, unless something keeps the user from acting or it is
     * still resting from the last time.
     *
     * @return whether it was raised
     */
    boolean raise() {
        if (shield != null || cooldown > 0 || !user.canUseShield() || !user.takePose(POSE)) {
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

    /** Lowers the shield after a parry, ready to raise again at once. */
    void endParried() {
        lower();
        cooldown = 0;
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
