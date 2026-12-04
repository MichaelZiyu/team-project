package game.interactor.gameModel.entities;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;

/**
 * data structure representing statistics of any entity such as hp, attack...
 */
public class EntityStats implements Serializable {
    private static final long serialVersionUID = 1L;

    private int maxHp;
    private int hp;
    private int attack;
    private double runCoefficient;
    private double walkingSpeed;

    public EntityStats(int hp, int attack, double runCoefficient, double walkingSpeed) {
        this.maxHp = hp;
        this.hp = hp;
        this.attack = attack;
        this.runCoefficient = runCoefficient;
        this.walkingSpeed = walkingSpeed;
    }

    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        if (maxHp == 0) {
            // Saved before anyone could be hurt: the hp was always full.
            maxHp = hp;
        }
    }

    /** Takes away hp, down to 0. */
    public void takeDamage(int damage) {
        setHp(hp - damage);
    }

    /** Sets the hp, kept between 0 and the maximum. */
    public void setHp(int hp) {
        this.hp = Math.clamp(hp, 0, maxHp);
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    /** Returns how much hp one attack takes away. */
    public int getAttack() {
        return attack;
    }

    /** Returns how many times faster running is than walking. */
    public double getRunCoefficient() {
        return runCoefficient;
    }

    /** Returns the walking speed, in pixels per tick. */
    public double getWalkingSpeed() {
        return walkingSpeed;
    }
}
