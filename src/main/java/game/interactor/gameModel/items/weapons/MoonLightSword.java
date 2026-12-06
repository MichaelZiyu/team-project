package game.interactor.gameModel.items.weapons;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.combat.bullets.BulletType;
import game.interactor.gameModel.entities.ChargeSpec;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entityStates.EntityStateMachine;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.interactions.SlashAttack;
import game.interactor.outputData.commands.SummonCommand;
import game.interactor.gameModel.core.GameSettings;
import java.awt.geom.Rectangle2D;

/**
 * A moonlight sword, a greatsword of moonlight, which slashes with magic, slowly: after each
 * slash it cannot be charged again for a while. Every press of the key charges it, while its user
 * walks slowly; let go of early, it slashes any of eight ways, as a sword does, only further and
 * harder, and through every enemy and bullet in the fan rather than the nearest. Let go of once
 * charged, its slash reaches further still, as much wider, and sends out a wave of
 * moonlight that flies on through everyone it touches. Heavy, it is not wielded in the air.
 */
public final class MoonLightSword extends MeleeWeapon {

    /** Names the animations of slashing with it; those named after it are of charging it. */
    private static final String SLASH = "moonlightswordslash";

    private static final ChargeSpec CHARGE = new ChargeSpec(
            GameSettings.MOONLIGHT_SWORD_CHARGE_TICKS,
            GameSettings.MOONLIGHT_SWORD_CHARGE_WALKING_SHARE, 0, false);

    private final SlashLooks slashes = new SlashLooks();

    /** The charged slash, bigger. */
    private final SlashLooks chargedSlashes = new SlashLooks();

    public MoonLightSword() {
        super(Sound.MOONLIGHT_SWORD, GameSettings.MOONLIGHT_SWORD_DAMAGE,
                GameSettings.MOONLIGHT_SWORD_RANGE, GameSettings.MOONLIGHT_SWORD_KNOCKBACK,
                GameSettings.MOONLIGHT_SWORD_ATTACK_INTERVAL);
    }

    @Override
    public void loadTexture(LoadTextureBoundary loader) {
        super.loadTexture(loader);
        slashes.load(loader, getTexturePath(), getRange(), getName() + "-slash");
        chargedSlashes.load(loader, getTexturePath(),
                GameSettings.MOONLIGHT_SWORD_CHARGED_RANGE, getName() + "-chargedslash");
    }

    /** A heavy blade, seen floating twice as big as in the hotbar. */
    @Override
    protected double getFloatingScale() {
        return 2;
    }

    /** Pressing the key always charges it, unless it is cooling down. */
    @Override
    protected void wield(Entity user) {
        user.startCharging(getName(), CHARGE,
                () -> user.makeSound(Sound.MOONLIGHT_SWORD_CHARGED));
    }

    /** Its slash is magic. */
    @Override
    public DamageType getDamageType() {
        return DamageType.MAGIC;
    }

    /** Its usual attack is the slash, let go of before it is charged. */
    @Override
    public String getAttackAnimation() {
        return SLASH;
    }

    @Override
    public boolean isUsedRepeatedly() {
        return false;
    }

    /** Slashes as the key is let go of: in full if it is charged by then. */
    @Override
    protected void letGo(Entity user) {
        EntityStateMachine state = user.getStateMachine();
        if (state.getAim() == null) {
            return; // It was not being charged, such as when stunned meanwhile.
        }
        boolean charged = state.isCharged();
        state.cancelCharge();
        if (user.startAttack(SLASH)) {
            user.makeSound(charged ? Sound.SWORD_WAVE : Sound.MOONLIGHT_SWORD);
            slash(user, charged);
            startCooldown(user);
        }
    }

    /** Slashes the way the movement keys held point, sending out a wave if it is charged. */
    private void slash(Entity user, boolean charged) {
        double[] way = user.getStateMachine().getHeldWay();
        int range = charged ? GameSettings.MOONLIGHT_SWORD_CHARGED_RANGE : getRange();
        attack(user, new SlashAttack(getDamage(), range,
                GameSettings.MOONLIGHT_SWORD_SPREAD_DEGREES, getKnockback(), way[0], way[1],
                getDamageType(), true));
        (charged ? chargedSlashes : slashes).show(user, way);
        if (charged) {
            Rectangle2D body = user.getSeenBox();
            InteractiveSystem.announce(new SummonCommand(BulletType.SWORD_WAVE, user.getId(),
                    body.getCenterX(), body.getCenterY(), way[0], way[1]));
        }
    }
}
