package game.interactor.gameModel.inventorysystem.items;

import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.systems.Attack;
import game.interactor.gameModel.systems.Interaction;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.StrikeAttack;
import game.interactor.gameModel.systems.SweepAttack;

/**
 * An item to attack with. By default it strikes the nearest target ahead; a weapon that does
 * anything else overrides {@link #strike}, or {@link #use} altogether.
 */
public abstract class Weapon extends Item {

    private final int damage;
    private final int range;
    private final double knockback;

    /**
     * Creates a weapon.
     *
     * @param damage how much hp it takes away
     * @param range how far ahead it reaches, in pixels
     * @param knockback how far it knocks its targets back, in pixels
     */
    protected Weapon(int damage, int range, double knockback) {
        this.damage = damage;
        this.range = range;
        this.knockback = knockback;
    }

    @Override
    public void use(Entity user) {
        if (user.startAttack(getName())) {
            strike(user);
        }
    }

    /** Does what the weapon does as its user starts an attack. */
    protected void strike(Entity user) {
        attack(user, new StrikeAttack(new SweepAttack(damage, range, knockback)));
    }

    /** Attacks the way the user faces. */
    protected final void attack(Entity user, Attack attack) {
        InteractiveSystem.broadcast(
                new Interaction(user, user.getStateMachine().getFacing(), attack));
    }

    @Override
    public boolean isUsedRepeatedly() {
        return true;
    }

    public int getDamage() {
        return damage;
    }

    public int getRange() {
        return range;
    }

    public double getKnockback() {
        return knockback;
    }
}
