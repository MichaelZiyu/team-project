package game.interactor.gameModel.items.weapons;

import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.items.Item;
import game.interactor.interactions.Attack;
import game.interactor.interactions.Interaction;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.interactions.StrikeAttack;
import game.interactor.interactions.SweepAttack;

/**
 * An item to attack with. Pressing its key {@link #wield wields} it and letting go
 * {@link #letGo lets go} of it, on the ground; in the air only if it is {@link #usableInAir
 * usable there}: there a charge let go of comes to nothing. By default it strikes the nearest
 * target ahead; a weapon that does anything else overrides {@link #strike}, or {@link #wield}.
 * Once an attack with it is over, each user waits its {@link #getAttackInterval attack interval}
 * before using it again.
 */
public abstract class Weapon extends Item {

    private final Sound sound;
    private final int damage;
    private final int range;
    private final double knockback;
    private final int attackInterval;

    /** How long each user waits before using it again. */
    protected final Cooldowns cooldowns = new Cooldowns();

    /**
     * Creates a weapon.
     *
     * @param sound the sound of attacking with it
     * @param damage how much hp it takes away
     * @param range how far ahead it reaches, in pixels
     * @param knockback how far it knocks its targets back, in pixels
     * @param attackInterval how many ticks its user waits after an attack is over
     */
    protected Weapon(Sound sound, int damage, int range, double knockback, int attackInterval) {
        this.sound = sound;
        this.damage = damage;
        this.range = range;
        this.knockback = knockback;
        this.attackInterval = attackInterval;
    }

    @Override
    public void tick() {
        super.tick();
        cooldowns.tick();
    }

    /** Returns whether it strikes close by or reaches far. */
    public abstract WeaponKind getKind();

    /** Uses it, as its user presses the attack key, unless they must still wait. */
    public final void use(Entity user) {
        if (canWield(user) && cooldowns.isReady(user)) {
            wield(user);
        }
    }

    /** Reacts to its user letting go of the attack key. */
    public final void release(Entity user) {
        if (canWield(user)) {
            letGo(user);
        } else {
            user.getStateMachine().cancelCharge();
        }
    }

    private boolean canWield(Entity user) {
        return user.isOnGround() || usableInAir(user);
    }

    /** Returns whether its user can use it in the air now. */
    protected abstract boolean usableInAir(Entity user);

    /** Does what pressing the key does: by default, swings it. */
    protected void wield(Entity user) {
        swing(user, getName());
    }

    /** Does what letting go of the key does. Most weapons do nothing. */
    protected void letGo(Entity user) {
    }

    /** Attacks, if the user can act, shown by the animations with a name. */
    protected final void swing(Entity user, String animations) {
        if (user.startAttack(animations)) {
            user.makeSound(sound);
            strike(user);
            startCooldown(user);
        }
    }

    /** Makes the user wait the attack interval once the attack they have started is over. */
    protected final void startCooldown(Entity user) {
        cooldowns.start(user, user.getStateMachine().getActionTicksLeft() + attackInterval);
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

    /** Reacts to its user pressing the key that changes weapons. Most weapons do nothing. */
    public void transform(Entity user) {
    }

    /** Returns whether holding the attack key down uses it again and again. */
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

    /** Returns the kind of harm its attack does: physical, unless it says otherwise. */
    public DamageType getDamageType() {
        return DamageType.PHYSICAL;
    }

    /** Returns what its user's animations of its usual attack are named after. */
    public String getAttackAnimation() {
        return getName();
    }

    /** Returns how many ticks its user waits after an attack with it is over. */
    public int getAttackInterval() {
        return attackInterval;
    }
}
