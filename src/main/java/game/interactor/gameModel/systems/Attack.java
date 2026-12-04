package game.interactor.gameModel.systems;

import game.interactor.gameModel.entityStates.Direction;

/** A way of attacking: whom it hits, and what it does to each of them. */
public interface Attack {

    /** Returns whether an attack in a direction gets to a target. */
    boolean reaches(Collidable attacker, Direction direction, Collidable target);

    /** Returns how much hp it takes away. */
    int damage();

    /** Returns how far it knocks the target back, in pixels. */
    double knockback();
}
