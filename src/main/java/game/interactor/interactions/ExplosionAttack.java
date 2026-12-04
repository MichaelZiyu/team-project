package game.interactor.interactions;

import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.outputData.commands.HitCommand;

import java.util.ArrayList;
import java.util.List;

/**
 * An attack on everyone around the attacker, on any side, which knocks them away. It is at its
 * strongest for those touching the attacker, and weaker with each step further away.
 *
 * @param damage how much hp it takes away at its strongest
 * @param damageDecay how much less that is each step
 * @param knockback how far it knocks its targets back at its strongest, in pixels
 * @param knockbackDecay how much less that is each step
 * @param stepDistance how long a step is, in pixels
 */
public record ExplosionAttack(
        int damage, int damageDecay, double knockback, double knockbackDecay,
        double stepDistance) implements Attack {

    @Override
    public boolean hurtsEveryone() {
        return true;
    }

    @Override
    public List<HitCommand> hit(
            InteractiveEntity attacker, Direction direction, List<InteractiveEntity> targets) {
        List<HitCommand> hits = new ArrayList<>();
        for (InteractiveEntity target : targets) {
            int steps = (int) (attacker.gapTo(target) / stepDistance);
            int hurt = Math.max(0, damage - steps * damageDecay);
            double push = Math.max(0, knockback - steps * knockbackDecay);
            if (hurt > 0 || push > 0) {
                double[] away = attacker.directionTo(target);
                hits.add(new HitCommand(target.getId(), attacker.getId(), hurt,
                        away[0] * push, away[1] * push, false));
            }
        }
        return hits;
    }
}
