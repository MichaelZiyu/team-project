package game.interactor.gameModel.inventorysystem.items;

import game.interactor.gameModel.bullets.BulletType;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.outputData.SummonCommand;

/** A staff, charged and aimed while the key is held, which summons a bullet once let go of. */
public final class Staff extends Item {

    @Override
    public void use(Entity user) {
        user.startCharging(getName());
    }

    @Override
    public void release(Entity user) {
        double[] aim = user.getStateMachine().getAim();
        if (aim != null) {
            user.getStateMachine().releaseCharge();
            InteractiveSystem.announce(new SummonCommand(
                    BulletType.ARCANE_PULSE, user.getId(), aim[0], aim[1]));
        }
    }

    @Override
    public boolean isUsedRepeatedly() {
        return true; // So that it charges once the last attack is over.
    }
}
