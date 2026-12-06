package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.combat.DamageType;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.combat.bullets.BulletType;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entities.Mark;
import game.interactor.gameModel.entityStates.Direction;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.SweepAttack;
import game.interactor.gameModel.core.GameSettings;

import java.awt.geom.Rectangle2D;

/**
 * A mage in a wide witch's hat. She keeps a player she sees between two distances, coming nearer
 * or backing away, and casts dark bolts, which drain the hp of whom they hit for a while. Now and then she casts her shadow beside a player; a moment later
 * she is there, and after drawing back she thrusts at where they stood, then is back where she
 * was. Her thrust reaches far and wide, as a band of shadow shows; a player who leaves its way in
 * time is missed.
 */
public class ShadowMage extends Mob {
    private static final long serialVersionUID = 1L;

    private static final String CAST = "cast";
    private static final String CHANT = "chant";
    private static final String APPEAR = "appear";
    private static final String THRUST = "thrust";
    private static final String BLINK = "blink";

    private enum Command {
        RELAX,
        ENGAGE,
        /** Her shadow is out, and she chants until she goes to it. */
        CHANT,
        /** She has appeared at her shadow, and draws back to thrust. */
        APPEAR,
        THRUST,
        /** She is back where she was. */
        BLINK
    }

    private transient Command command = Command.RELAX;

    private transient int commandTicks;

    /** How many ticks are left until she may cast her shadow again. */
    private transient int skillCooldown = GameSettings.SHADOW_MAGE_SKILL_COOLDOWN / 2;

    /** Where she was before going to her shadow, and where the player stood beside it. */
    private transient double homeX;
    private transient double homeY;
    private transient double targetX;
    private transient double targetY;

    public ShadowMage(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.SHADOW_MAGE_HP,
                GameSettings.SHADOW_MAGE_ATTACK,
                1,
                GameSettings.SHADOW_MAGE_WALKING_SPEED
        ), id, textureLoader);
    }

    @Override
    public EntityType getType() {
        return EntityType.SHADOW_MAGE;
    }

    @Override
    public void act(InteractiveEntity player) {
        if (command == null) { // Loaded from a save.
            command = Command.RELAX;
        }
        commandTicks++;
        if (skillCooldown > 0) {
            skillCooldown--;
        }
        switch (command) {
            case RELAX -> {
                if (isNear(player, GameSettings.SHADOW_MAGE_SIGHT_RANGE)) {
                    start(Command.ENGAGE);
                } else {
                    wander();
                }
            }
            case ENGAGE -> engage(player);
            case CHANT -> chant();
            case APPEAR -> thrust();
            case THRUST -> blinkBack();
            case BLINK -> {
                if (!stateManager.isBusy()) {
                    start(Command.ENGAGE);
                }
            }
        }
    }

    private void start(Command next) {
        command = next;
        commandTicks = 0;
    }

    private void engage(InteractiveEntity player) {
        if (!isNear(player, GameSettings.SHADOW_MAGE_SIGHT_RANGE)) {
            start(Command.RELAX);
        } else if (!stateManager.canAct()) {
            stand();
        } else if (skillCooldown == 0) {
            castShadow(player);
        } else if (canAttack()) {
            stand();
            face(player);
            stateManager.perform(stateManager.facing(CAST));
            shoot(BulletType.DARK_BOLT, player, 0.6);
            makeSound(Sound.MAGE_CAST);
            startCooldown();
        } else {
            keepBetween(player, GameSettings.SHADOW_MAGE_KEEP_AWAY,
                    GameSettings.SHADOW_MAGE_KEEP_CLOSE);
        }
    }

    /** Casts her shadow on a side of the player, chosen at random, and chants. */
    private void castShadow(InteractiveEntity player) {
        stand();
        face(player);
        double angle = Math.random() * 2 * Math.PI;
        double[] feet = player.getLocation();
        targetX = feet[0];
        targetY = feet[1];
        homeX = getLocation()[0];
        homeY = getLocation()[1];
        showMark(new Mark(Mark.Kind.SHADOW,
                targetX + Math.cos(angle) * GameSettings.SHADOW_MAGE_SHADOW_DISTANCE,
                targetY + Math.sin(angle) * GameSettings.SHADOW_MAGE_SHADOW_DISTANCE,
                player.getElevation()));
        stateManager.startPose(CHANT);
        makeSound(Sound.MAGE_SHADOW);
        start(Command.CHANT);
    }

    /** Goes to her shadow once she has chanted long enough, unless she is stopped. */
    private void chant() {
        if (stateManager.isStunned()) {
            stateManager.endPose();
            showMark(null);
            skillCooldown = GameSettings.SHADOW_MAGE_SKILL_COOLDOWN / 2;
            start(Command.ENGAGE);
            return;
        }
        if (commandTicks < GameSettings.SHADOW_MAGE_SHADOW_TICKS) {
            return;
        }
        Mark shadow = getMark();
        stateManager.endPose();
        makeSound(Sound.MAGE_TELEPORT);
        setLocation(shadow.x(), shadow.y());
        showMark(null);
        makeSound(Sound.MAGE_TELEPORT);
        // She thrusts at where the player stood: one who moved away is missed.
        stateManager.face(targetX - shadow.x(), targetY - shadow.y());
        stateManager.perform(APPEAR, GameSettings.SHADOW_MAGE_APPEAR_TICKS);
        start(Command.APPEAR);
    }

    private void thrust() {
        if (stateManager.isBusy()) {
            return;
        }
        stateManager.perform(stateManager.facing(THRUST));
        makeSound(Sound.MAGE_THRUST);
        strike();
        showThrust(stateManager.getFacing());
        start(Command.THRUST);
    }

    /** Marks where her thrust hits, made one way: from her to as far as it reaches, as wide. */
    private void showThrust(Direction direction) {
        Rectangle2D area = getAttack().area(this, direction);
        double farX = direction.x() > 0 ? area.getMaxX()
                : direction.x() < 0 ? area.getMinX() : area.getCenterX();
        double farY = direction.y() > 0 ? area.getMaxY()
                : direction.y() < 0 ? area.getMinY() : area.getCenterY();
        double width = direction.x() != 0 ? area.getHeight() : area.getWidth();
        showMark(new Mark(Mark.Kind.THRUST, farX, farY, getElevation(), width));
    }

    private void blinkBack() {
        if (stateManager.isBusy()) {
            return;
        }
        showMark(null);
        makeSound(Sound.MAGE_TELEPORT);
        setLocation(homeX, homeY);
        stateManager.perform(BLINK);
        skillCooldown = GameSettings.SHADOW_MAGE_SKILL_COOLDOWN;
        start(Command.BLINK);
    }

    @Override
    protected int getAttackCooldown() {
        return GameSettings.SHADOW_MAGE_ATTACK_COOLDOWN;
    }

    /** Her thrust, far and wide; her dark bolts hurt by themselves. */
    @Override
    protected SweepAttack getAttack() {
        return new SweepAttack(GameSettings.SHADOW_MAGE_THRUST_DAMAGE,
                GameSettings.SHADOW_MAGE_THRUST_RANGE, GameSettings.SHADOW_MAGE_THRUST_SPREAD,
                GameSettings.SHADOW_MAGE_THRUST_KNOCKBACK, DamageType.MAGIC);
    }

    @Override
    public int getWidth() {
        return GameSettings.PLAYER_WIDTH;
    }

    @Override
    public int getHeight() {
        return GameSettings.PLAYER_HEIGHT;
    }

    @Override
    public void loadTexture() {
        stateManager.loadTexture("textures/mobs/shadowmage", getWidth(), getHeight());
    }

    @Override
    public int getDefense() {
        return GameSettings.SHADOW_MAGE_DEFENSE;
    }

    @Override
    public int getMagicResist() {
        return GameSettings.SHADOW_MAGE_MAGIC_RESIST;
    }
}
