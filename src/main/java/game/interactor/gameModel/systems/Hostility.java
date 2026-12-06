package game.interactor.gameModel.systems;

import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;

/** Who may reach and hurt whom: shared by the systems that settle attacks and bullets. */
final class Hostility {

    private Hostility() {
    }

    /** Returns whether an attacker may hurt a target: one it can reach, of a team it fights. */
    static boolean canHurt(InteractiveEntity attacker, InteractiveEntity target) {
        return canReach(attacker, target) && attacker.getTeam().canHurt(target.getTeam());
    }

    /** Returns whether an attacker can reach a target at all, whatever their teams. */
    static boolean canReach(InteractiveEntity attacker, InteractiveEntity target) {
        return target != attacker
                && attacker.isCollidable()
                && target.isCollidable();
    }
}
