package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entities.Mark;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.Attack;
import game.interactor.interactions.LaserAttack;
import game.interactor.gameModel.core.GameSettings;

import java.awt.geom.Rectangle2D;

/**
 * An exiled machine soldier with a long laser rifle. Once she sees a player, she draws it and
 * crouches, following them with her aim, which every computer shows as a thin red line; then her
 * aim locks, the line thickening, and a moment later the laser hits everyone along it at once. A
 * player who leaves her sight before that is let go. While her rifle cools down, she keeps a
 * player she sees between two distances, coming nearer or backing away, nearly as fast as a
 * player runs: backing away, she steps aside now and then, either way at random, to dodge. Harmful
 * statuses last twice as long on her.
 */
public class LaserSniper extends Mob {
    private static final long serialVersionUID = 1L;

    private static final String DRAW = "draw";
    private static final String AIM = "aim";
    private static final String LOCK = "lock";
    private static final String FIRE = "fire";

    private enum Command {
        RELAX,
        DRAW,
        AIM,
        LOCK,
        FIRE
    }

    private transient Command command = Command.RELAX;

    /** Which way she steps aside as she backs away: -1 left of it, 1 right, 0 straight back. */
    private transient int dodgeSide;

    /** How many ticks until she chooses again which way to step aside. */
    private transient int dodgeTicks;

    /** How many ticks she has followed her command for. */
    private transient int commandTicks;

    /** The way her aim locked, for a length of 1. */
    private transient double aimX;
    private transient double aimY;

    /** How high the far end of her locked aim is drawn: on, through her target, at full reach. */
    private transient double reachHeight;

    public LaserSniper(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.LASER_SNIPER_HP,
                GameSettings.LASER_SNIPER_ATTACK,
                1,
                GameSettings.LASER_SNIPER_WALKING_SPEED
        ), id, textureLoader);
    }

    @Override
    public EntityType getType() {
        return EntityType.LASER_SNIPER;
    }

    @Override
    public void act(InteractiveEntity player) {
        if (command == null) { // Loaded from a save.
            command = Command.RELAX;
        }
        commandTicks++;
        switch (command) {
            case RELAX -> relax(player);
            case DRAW -> draw(player);
            case AIM -> aim(player);
            case LOCK -> lock(player);
            case FIRE -> fire();
        }
    }

    private void start(Command next) {
        command = next;
        commandTicks = 0;
    }

    private void relax(InteractiveEntity player) {
        boolean seen = isNear(player, GameSettings.LASER_SNIPER_SIGHT_RANGE);
        if (seen && canAttack() && stateManager.canAct()) {
            stand();
            face(player);
            stateManager.perform(stateManager.facing(DRAW));
            makeSound(Sound.LASER_DRAW);
            start(Command.DRAW);
        } else if (seen && stateManager.canAct()) {
            // Waiting for her rifle to cool down, at the distance she shoots best from.
            keepBetween(player, GameSettings.LASER_SNIPER_KEEP_AWAY,
                    GameSettings.LASER_SNIPER_KEEP_CLOSE);
        } else if (seen) {
            stand();
        } else {
            wander();
        }
    }

    private void draw(InteractiveEntity player) {
        if (stateManager.isBusy()) {
            return;
        }
        if (!stateManager.startPose(AIM)) {
            start(Command.RELAX);
            return;
        }
        start(Command.AIM);
        aim(player);
    }

    /** Crouches, following the player with her aim, until it locks. */
    private void aim(InteractiveEntity player) {
        if (losesSightOf(player)) {
            letGo();
            return;
        }
        stand();
        face(player);
        Rectangle2D target = player.getBox();
        showMark(new Mark(Mark.Kind.AIM,
                target.getCenterX(), target.getCenterY(), player.getElevation()));
        if (commandTicks >= GameSettings.LASER_SNIPER_AIM_TICKS) {
            double[] from = muzzle();
            double right = target.getCenterX() - from[0];
            double up = target.getCenterY() - from[1];
            double length = Math.max(Math.hypot(right, up), 1);
            aimX = right / length;
            aimY = up / length;
            // As drawn, her line runs straight from her through her target, on to its reach.
            reachHeight = getElevation() + (player.getElevation() - getElevation())
                    * GameSettings.LASER_SNIPER_SIGHT_RANGE / length;
            stateManager.endPose();
            stateManager.startPose(LOCK);
            makeSound(Sound.LASER_LOCK);
            showMark(new Mark(Mark.Kind.LOCK, reachX(), reachY(), reachHeight));
            start(Command.LOCK);
        }
    }

    /** Holds her locked aim, then fires. */
    private void lock(InteractiveEntity player) {
        if (losesSightOf(player)) {
            letGo();
            return;
        }
        stand();
        if (commandTicks < GameSettings.LASER_SNIPER_LOCK_TICKS) {
            return;
        }
        stateManager.endPose();
        stateManager.perform(
                stateManager.facing(FIRE), GameSettings.LASER_SNIPER_BEAM_TICKS);
        makeSound(Sound.LASER_FIRE);
        strike();
        showMark(new Mark(Mark.Kind.BEAM, reachX(), reachY(), reachHeight));
        startCooldown();
        start(Command.FIRE);
    }

    /** Lets the beam be seen, then rests while her rifle cools down. */
    private void fire() {
        if (commandTicks >= GameSettings.LASER_SNIPER_BEAM_TICKS) {
            showMark(null);
            start(Command.RELAX);
        }
    }

    /** Backs away aslant, to one side or the other, or straight, chosen anew now and then. */
    @Override
    protected void backAwayFrom(InteractiveEntity target) {
        if (dodgeTicks <= 0) {
            dodgeSide = (int) Math.floor(Math.random() * 3) - 1;
            dodgeTicks = GameSettings.LASER_SNIPER_DODGE_TICKS / 2
                    + (int) (Math.random() * GameSettings.LASER_SNIPER_DODGE_TICKS);
        }
        dodgeTicks--;
        // Half way between straight away and straight aside.
        double away = Math.atan2(-distanceUp(target), -distanceRight(target));
        walkTowardsAngle(away + dodgeSide * Math.PI / 4);
    }

    /** Returns whether she has to stop aiming: the player left her sight, or she is stunned. */
    private boolean losesSightOf(InteractiveEntity player) {
        return !isNear(player, GameSettings.LASER_SNIPER_SIGHT_RANGE)
                || stateManager.isStunned();
    }

    private void letGo() {
        stateManager.endPose();
        showMark(null);
        start(Command.RELAX);
    }

    /** Returns where her laser leaves from: the middle of her body, where her rifle is. */
    private double[] muzzle() {
        Rectangle2D body = getBox();
        return new double[]{body.getCenterX(), body.getCenterY()};
    }

    private double reachX() {
        return muzzle()[0] + aimX * GameSettings.LASER_SNIPER_SIGHT_RANGE;
    }

    private double reachY() {
        return muzzle()[1] + aimY * GameSettings.LASER_SNIPER_SIGHT_RANGE;
    }

    @Override
    protected Attack getAttack() {
        return new LaserAttack(aimX, aimY, GameSettings.LASER_SNIPER_SIGHT_RANGE,
                GameSettings.LASER_SNIPER_BEAM_HALF_WIDTH, stats.getAttack(),
                GameSettings.LASER_SNIPER_KNOCKBACK);
    }

    @Override
    protected double getStatusSensitivity() {
        return GameSettings.LASER_SNIPER_STATUS_SENSITIVITY;
    }

    @Override
    protected int getAttackCooldown() {
        return GameSettings.LASER_SNIPER_COOLDOWN;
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
        stateManager.loadTexture("textures/mobs/lasersniper", getWidth(), getHeight());
    }

    @Override
    public int getDefense() {
        return GameSettings.LASER_SNIPER_DEFENSE;
    }

    @Override
    public int getMagicResist() {
        return GameSettings.LASER_SNIPER_MAGIC_RESIST;
    }
}
