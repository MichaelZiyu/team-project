package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.core.GameSettings;

/** A maggot out of a fission beast: small and quick, it crawls after a player and bites. */
public class Maggot extends Brawler {
    private static final long serialVersionUID = 1L;

    public Maggot(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.MAGGOT_HP,
                GameSettings.MAGGOT_ATTACK,
                1,
                GameSettings.MAGGOT_WALKING_SPEED
        ), id, textureLoader);
    }

    @Override
    public EntityType getType() {
        return EntityType.MAGGOT;
    }

    @Override
    protected int getSightRange() {
        return GameSettings.MAGGOT_SIGHT_RANGE;
    }

    @Override
    protected int getReach() {
        return GameSettings.MAGGOT_ATTACK_RANGE;
    }

    @Override
    protected double getKnockback() {
        return 0;
    }

    @Override
    protected int getAttackCooldown() {
        return GameSettings.MAGGOT_ATTACK_COOLDOWN;
    }

    @Override
    protected Sound getAttackSound() {
        return Sound.MAGGOT_BITE;
    }

    /** It crawls without a sound. */
    @Override
    protected Sound getStepSound() {
        return null;
    }

    @Override
    public int getWidth() {
        return GameSettings.MAGGOT_WIDTH;
    }

    @Override
    public int getHeight() {
        return GameSettings.MAGGOT_HEIGHT;
    }

    @Override
    public void loadTexture() {
        stateManager.loadTexture("textures/mobs/maggot", getWidth(), getHeight());
    }

    @Override
    public int getDefense() {
        return GameSettings.MAGGOT_DEFENSE;
    }

    @Override
    public int getMagicResist() {
        return GameSettings.MAGGOT_MAGIC_RESIST;
    }
}
