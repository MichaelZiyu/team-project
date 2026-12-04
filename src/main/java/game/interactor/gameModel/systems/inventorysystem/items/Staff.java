package game.interactor.gameModel.systems.inventorysystem.items;

import game.interactor.gameModel.bullets.BulletType;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.outputData.commands.SummonCommand;
import game.settings.GameSettings;

/**
 * A staff, charged and aimed while the key is held, which summons a bullet when let go of once it
 * is charged.
 */
public final class Staff extends Item {

    @Override
    public void use(Entity user) {
        user.startCharging(getName(), GameSettings.STAFF_CHARGE_TICKS);
    }

    @Override
    public void release(Entity user) {
        double[] aim = user.getStateMachine().getAim();
        if (user.getStateMachine().releaseCharge()) {
            InteractiveSystem.announce(new SummonCommand(
                    BulletType.ARCANE_PULSE, user.getId(), aim[0], aim[1]));
        }
    }

    @Override
    public boolean isUsedRepeatedly() {
        return true; // So that it charges once the last attack is over.
    }
}
