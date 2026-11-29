package game.interactor.gameModel.entities;

import game.settings.GameSettings;

import java.io.Serializable;

/**
 * data structure representing statistics of any entity such as hp, attack...
 */
public class EntityStats implements Serializable {
    private static final long serialVersionUID = 1L;

    private int hp;
    private int attack;
    private double runCoefficient;
    private double walkingSpeed;

    public EntityStats(int hp, int attack, double runCoefficient, double walkingSpeed) {
        this.hp = hp;
        this.attack = attack;
        this.runCoefficient = runCoefficient;
        this.walkingSpeed = walkingSpeed;
    }

}
