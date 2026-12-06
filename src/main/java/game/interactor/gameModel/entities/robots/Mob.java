package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.combat.bullets.BulletType;
import game.interactor.gameModel.entities.Entity;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.entities.Mark;
import game.interactor.gameModel.entityStates.StatusState;
import game.interactor.gameModel.systems.InteractiveSystem;
import game.interactor.gameModel.systems.inventorysystem.InventorySystem;
import game.interactor.gameModel.systems.systemBoundaries.Altitude;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.gameModel.systems.systemBoundaries.Team;
import game.interactor.interactions.Attack;
import game.interactor.interactions.Interaction;
import game.interactor.outputData.commands.SummonCommand;
import game.settings.GameSettings;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * A monster. Each kind decides what to do in {@link #act}, out of the
 * abilities all mobs have here.
 *
 * <p>Only the host's computer decides what its mobs do: the others are told where each is, the
 * animation it shows, and the {@link Mark} it shows, if any. Whatever else a mob makes, such as
 * the mobs it splits into ({@link #bear}), is made on the host's alone.
 */
public abstract class Mob extends Entity implements Robot {
    private static final long serialVersionUID = 1L;

    /**
     * A mob another brings into the world, such as by splitting, for the world to create.
     *
     * @param type what kind of mob
     * @param x the middle of its feet, in world pixels
     * @param y the bottom of its feet, in world pixels
     * @param knockbackX how far it is thrown to the right as it comes, in pixels
     * @param knockbackY how far it is thrown up as it comes, in pixels
     */
    public record Offspring(
            EntityType type, double x, double y, double knockbackX, double knockbackY) {
    }

    /** How many ticks are left until the mob may attack again. */
    private int cooldown;

    /** Whether the mob, with nothing to do, is walking about, and for how many more ticks. */
    private boolean wandering;
    private int wanderTicks;
    private double wanderAngle;

    /** The mobs it brought into the world since they were last taken, such as by splitting. */
    private transient List<Offspring> offspring;

    /** What place it marks, which every computer shows; null for none. */
    private transient Mark mark;

    protected Mob(EntityStats stats, String id, LoadTextureBoundary textureLoader) {
        super(stats, id, textureLoader);
    }

    /** Returns how many ticks the mob waits between attacks. */
    protected abstract int getAttackCooldown();

    /** Returns how the mob attacks. */
    protected abstract Attack getAttack();

    @Override
    public Team getTeam() {
        return Team.MOBS;
    }

    /** It is in the air if it flies; blows from the ground do not reach it there. */
    @Override
    public Altitude getAltitude() {
        return isFlying() ? Altitude.AIR : Altitude.GROUND;
    }

    /**
     * Returns how many times longer than usual harmful statuses last on the mob: 1 for most;
     * more for a mob that is sensitive to them.
     */
    protected double getStatusSensitivity() {
        return 1;
    }

    /** A mob never goes into water: to it, water is a wall, like any other. */
    @Override
    protected boolean entersWater() {
        return false;
    }

    @Override
    public void addStatus(StatusState status) {
        if (status.isHarmful()) {
            status.lengthen(getStatusSensitivity());
        }
        super.addStatus(status);
    }

    /** Returns the sound of the mob's attack. */
    protected Sound getAttackSound() {
        return Sound.PUNCH;
    }

    /**
     * Brings mobs into the world around the mob, such as those it splits into, thrown out of it
     * evenly on every side.
     *
     * @param type what kind of mob
     * @param count how many
     * @param throwDistance how far each is thrown, in pixels
     */
    protected final void bear(EntityType type, int count, double throwDistance) {
        if (offspring == null) {
            offspring = new ArrayList<>();
        }
        double start = Math.random() * 2 * Math.PI;
        for (int i = 0; i < count; i++) {
            double angle = start + i * 2 * Math.PI / count;
            double x = Math.cos(angle);
            double y = Math.sin(angle);
            // A little apart, so that they are pushed apart the right way.
            offspring.add(new Offspring(type, getLocation()[0] + x * 4, getLocation()[1] + y * 4,
                    x * throwDistance, y * throwDistance));
        }
    }

    /**
     * Returns the mobs it brought into the world since this was last asked, for the world to
     * create.
     */
    public final List<Offspring> takeOffspring() {
        if (offspring == null) {
            return List.of();
        }
        List<Offspring> taken = List.copyOf(offspring);
        offspring.clear();
        return taken;
    }

    /** Returns the place it marks, which every computer shows; null for none. */
    public final Mark getMark() {
        return mark;
    }

    /**
     * Marks a place, or nothing, as another computer reports, or as the mob decides.
     *
     * @param mark the mark, or null for none
     */
    public final void showMark(Mark mark) {
        this.mark = mark;
    }

    @Override
    public void tick() {
        super.tick();
        if (cooldown > 0) {
            cooldown--;
        }
    }

    protected boolean canAttack() {
        return cooldown == 0;
    }

    /** Attacks the way the mob faces, if it can act. */
    protected void attack() {
        if (startAttack(InventorySystem.EMPTY_HANDS)) {
            makeSound(getAttackSound());
            strike();
            startCooldown();
        }
    }

    /** Does what the mob's attack does, without showing it. */
    protected final void strike() {
        strike(getAttack());
    }

    /** Does what an attack does, the way the mob faces, without showing it. */
    protected final void strike(Attack attack) {
        InteractiveSystem.broadcast(new Interaction(this, stateManager.getFacing(), attack));
    }

    /**
     * Shoots a bullet from the mob's middle at the middle of a target, as far as it is now: it
     * vanishes there if it touches no one on the way.
     *
     * @param bullet the kind of bullet
     * @param target whom it is aimed at
     * @param height how high up the mob it leaves from, as a share of its height
     */
    protected final void shoot(BulletType bullet, InteractiveEntity target, double height) {
        // Straight across the picture, from where the mob is drawn to where the target is.
        double fromX = getLocation()[0];
        double fromY = getLocation()[1] + getElevation() + getHeight() * height;
        Rectangle2D aim = target.getSeenBox();
        double right = aim.getCenterX() - fromX;
        double up = aim.getCenterY() - fromY;
        double distance = Math.max(Math.hypot(right, up), 1);
        // A kind that homes in goes after the target; the others fly straight there.
        InteractiveSystem.announce(new SummonCommand(bullet, getId(), fromX, fromY,
                right / distance, up / distance, distance, target.getId()));
    }

    /** Turns to face an entity, without walking. */
    protected final void face(InteractiveEntity target) {
        stateManager.face(distanceRight(target), distanceUp(target));
    }

    /** Makes the mob wait before it may attack again. */
    protected final void startCooldown() {
        cooldown = getAttackCooldown();
    }

    /** Returns whether an entity is within a distance, in pixels, and not out of reach. */
    protected boolean isNear(InteractiveEntity other, double distance) {
        return other.isCollidable()
                && Math.hypot(distanceRight(other), distanceUp(other)) <= distance;
    }

    /**
     * Returns about how far the mob goes in a tick, on average, while it is after a player, in
     * pixels: as fast as it walks, unless it moves by fits and starts.
     */
    public double getAverageSpeed() {
        return stats.getWalkingSpeed();
    }

    /** Stops walking. */
    protected void stand() {
        stateManager.resetMovement();
    }

    /** Starts walking towards an entity, facing it. */
    protected void walkTowards(InteractiveEntity target) {
        walk(distanceRight(target), distanceUp(target));
    }

    /** Walks towards an entity, jumping onto a terrace in the way. */
    protected void pursue(InteractiveEntity target) {
        walkTowards(target);
        if (isBlockedByTerrace()) {
            jump();
        }
    }

    /**
     * Starts walking across the way to an entity, in the one of the eight ways nearest to that.
     *
     * @param side 1 to go one way around it, -1 to go the other
     */
    protected void walkAround(InteractiveEntity target, int side) {
        walkOneOfEightWays(-distanceUp(target) * side, distanceRight(target) * side);
    }

    /**
     * Keeps an entity between two distances: walks away from it when it is nearer, after it when
     * it is further, jumping onto terraces in the way, and otherwise stands facing it.
     *
     * @param target whom it keeps its distance from
     * @param nearest how near it lets it come, in pixels
     * @param furthest how far it lets it go, in pixels
     */
    protected void keepBetween(InteractiveEntity target, double nearest, double furthest) {
        if (isNear(target, nearest)) {
            backAwayFrom(target);
        } else if (!isNear(target, furthest)) {
            pursue(target);
        } else {
            stand();
            face(target);
        }
    }

    /** Backs away from an entity it keeps its distance from: straight away, unless it dodges. */
    protected void backAwayFrom(InteractiveEntity target) {
        walkAwayFrom(target);
    }

    /** Starts walking straight away from an entity. */
    protected void walkAwayFrom(InteractiveEntity target) {
        walk(-distanceRight(target), -distanceUp(target));
    }

    /** Walks about at random, now and then resting, and jumping onto terraces in the way. */
    protected void wander() {
        if (wanderTicks > 0) {
            wanderTicks--;
        } else if (isOnGround() || isFlying()) { // Stopping in a jump would drop it back down.
            wandering = !wandering;
            wanderTicks = (int) ((0.5 + Math.random())
                    * (wandering ? GameSettings.MOB_WALK_TICKS : GameSettings.MOB_REST_TICKS));
            wanderAngle = Math.random() * 2 * Math.PI;
        }
        if (!wandering) {
            stand();
            return;
        }
        walkTowardsAngle(wanderAngle);
        if (isBlockedByTerrace()) {
            jump();
        }
    }

    /** Starts walking in the one of the eight ways nearest to a direction, in radians. */
    protected final void walkTowardsAngle(double angle) {
        double far = GameSettings.SIMULATION_DISTANCE;
        walkOneOfEightWays(Math.cos(angle) * far, Math.sin(angle) * far);
    }

    /** Starts walking in the one of the eight ways nearest to this far right and this far up. */
    protected final void walkOneOfEightWays(double right, double up) {
        // Less than half of a diagonal's angle away from straight is straight.
        double least = Math.max(Math.abs(right), Math.abs(up)) * Math.tan(Math.PI / 8);
        walk(Math.abs(right) < least ? 0 : right, Math.abs(up) < least ? 0 : up);
    }

    /**
     * Walks on to a place, or stands there once it is less than a step away.
     *
     * @return whether it is there
     */
    protected final boolean walkTo(double x, double y) {
        double right = x - getLocation()[0];
        double up = y - getLocation()[1];
        if (Math.abs(right) <= stats.getWalkingSpeed() && Math.abs(up) <= stats.getWalkingSpeed()) {
            stand();
            return true;
        }
        walk(right, up);
        return false;
    }

    /** Starts walking to a place this far to the right and this far up. */
    private void walk(double right, double up) {
        stand();
        // The mob faces the way it was told last, so that is the longer way.
        if (Math.abs(right) > Math.abs(up)) {
            walkUpOrDown(up);
            walkLeftOrRight(right);
        } else {
            walkLeftOrRight(right);
            walkUpOrDown(up);
        }
    }

    /** Walks left or right, unless that is less than a step. */
    private void walkLeftOrRight(double right) {
        if (right > stats.getWalkingSpeed()) {
            stateManager.startMovingRight();
        } else if (right < -stats.getWalkingSpeed()) {
            stateManager.startMovingLeft();
        }
    }

    /** Walks up or down, unless that is less than a step. */
    private void walkUpOrDown(double up) {
        if (up > stats.getWalkingSpeed()) {
            stateManager.startMovingForward();
        } else if (up < -stats.getWalkingSpeed()) {
            stateManager.startMovingBackward();
        }
    }

    protected final double distanceRight(InteractiveEntity other) {
        return other.getLocation()[0] - getLocation()[0];
    }

    protected final double distanceUp(InteractiveEntity other) {
        return other.getLocation()[1] - getLocation()[1];
    }
}
