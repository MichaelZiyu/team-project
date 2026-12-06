package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entityStates.StatusState;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.Attack;
import game.interactor.interactions.TouchAttack;
import game.interactor.gameModel.core.GameSettings;

/**
 * A black bear eaten through by maggots. It never attacks: once a player comes near, it tears
 * apart down the middle, and the maggots ({@link Maggot}) crawl out of it, which is the end of
 * it. Killed before that, it is simply dead.
 */
public class FissionBeast extends Mob {
    private static final long serialVersionUID = 1L;

    private static final String SPLIT = "split";

    /** Whether it is tearing apart. */
    private transient boolean splitting;

    public FissionBeast(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.FISSION_BEAST_HP,
                0,
                1,
                GameSettings.FISSION_BEAST_WALKING_SPEED
        ), id, textureLoader);
    }

    @Override
    public EntityType getType() {
        return EntityType.FISSION_BEAST;
    }

    @Override
    public void act(InteractiveEntity player) {
        if (stats.getHp() <= 0) {
            return; // Torn apart already, or killed: it bears nothing more.
        }
        if (splitting) {
            if (!stateManager.isBusy()) {
                bear(EntityType.MAGGOT, GameSettings.FISSION_BEAST_MAGGOTS,
                        GameSettings.MAGGOT_SCATTER);
                stats.setHp(0); // Nobody killed it: it is worth nothing.
            }
        } else if (isNear(player, GameSettings.FISSION_BEAST_SIGHT_RANGE)
                && stateManager.canAct()) {
            stand();
            stateManager.perform(SPLIT);
            makeSound(Sound.FISSION_SPLIT);
            splitting = true;
        } else {
            wander();
        }
    }

    /** Nothing stops it once it tears apart. */
    @Override
    public void addStatus(StatusState status) {
        if (!splitting) {
            super.addStatus(status);
        }
    }

    @Override
    protected int getAttackCooldown() {
        return 0;
    }

    /** It has no attack: this one, never used, does nothing. */
    @Override
    protected Attack getAttack() {
        return new TouchAttack(0, 0, 0);
    }

    @Override
    public int getWidth() {
        return GameSettings.FISSION_BEAST_WIDTH;
    }

    @Override
    public int getHeight() {
        return GameSettings.FISSION_BEAST_HEIGHT;
    }

    @Override
    public void loadTexture() {
        stateManager.loadTexture("textures/mobs/fissionbeast", getWidth(), getHeight());
    }

    @Override
    public int getDefense() {
        return GameSettings.FISSION_BEAST_DEFENSE;
    }

    @Override
    public int getMagicResist() {
        return GameSettings.FISSION_BEAST_MAGIC_RESIST;
    }
}
