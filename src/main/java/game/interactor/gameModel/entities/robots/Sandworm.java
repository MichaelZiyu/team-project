package game.interactor.gameModel.entities.robots;

import game.data.LoadTextureBoundary;
import game.interactor.gameModel.core.Sound;
import game.interactor.gameModel.entities.EntityStats;
import game.interactor.gameModel.entities.EntityType;
import game.interactor.gameModel.systems.systemBoundaries.Altitude;
import game.interactor.gameModel.systems.systemBoundaries.InteractiveEntity;
import game.interactor.interactions.Attack;
import game.interactor.interactions.SweepAttack;
import game.interactor.gameModel.core.GameSettings;

/**
 * A sandworm, which lives under the ground, wherever that is. While no player is near, it puts
 * its head out to breathe, still; when one comes closer, it goes under, where nothing reaches it,
 * and moves about, seen only as sand stirring; when one comes closer still, it comes out and
 * attacks them, until they get away.
 */
public class Sandworm extends Mob {
    private static final long serialVersionUID = 1L;

    /** How it is under the ground: its animations of resting and moving there end in this. */
    static final String BURROWED = "burrowed";

    private static final String BREATHE = "breathe";
    private static final String DIVE = "dive";
    private static final String EMERGE = "emerge";

    private enum Command {
        /** Under the ground, moving about. */
        PROWL,
        /** Its head out, breathing, still. */
        BREATHE,
        /** Out of the ground, after a player. */
        HUNT,
        /** Going under the ground. */
        DIVE,
        /** Coming out of the ground, to breathe or to hunt. */
        EMERGE
    }

    private transient Command command;

    /** What it does once out of the ground. */
    private transient Command afterEmerging;

    public Sandworm(String id, LoadTextureBoundary textureLoader) {
        super(new EntityStats(
                GameSettings.SANDWORM_HP,
                GameSettings.SANDWORM_ATTACK,
                1,
                GameSettings.SANDWORM_WALKING_SPEED
        ), id, textureLoader);
        stateManager.setStance(BURROWED);
        command = Command.PROWL;
    }

    @Override
    public EntityType getType() {
        return EntityType.SANDWORM;
    }

    /** Under the ground, nothing reaches it, and it touches nobody. */
    @Override
    public Altitude getAltitude() {
        return BURROWED.equals(stateManager.getStance()) ? Altitude.UNDERGROUND : Altitude.GROUND;
    }

    @Override
    public void act(InteractiveEntity player) {
        if (command == null) { // Loaded from a save.
            command = Command.PROWL;
            stateManager.setStance(BURROWED);
        }
        boolean far = !isNear(player, GameSettings.SANDWORM_BREATHE_RANGE);
        boolean close = isNear(player, GameSettings.SANDWORM_HUNT_RANGE);
        switch (command) {
            case PROWL -> {
                if (far) {
                    emerge(Command.BREATHE);
                } else if (close) {
                    emerge(Command.HUNT);
                } else {
                    wander();
                }
            }
            case BREATHE -> {
                if (!far) {
                    dive();
                } else {
                    stand();
                }
            }
            case HUNT -> hunt(player, close);
            case DIVE -> {
                if (!stateManager.isBusy()) {
                    stateManager.setStance(BURROWED);
                    command = Command.PROWL;
                }
            }
            case EMERGE -> {
                if (!stateManager.isBusy()) {
                    command = afterEmerging;
                    if (command == Command.BREATHE) {
                        stateManager.startPose(BREATHE);
                    }
                }
            }
        }
    }

    private void hunt(InteractiveEntity player, boolean close) {
        if (!close) {
            dive();
        } else if (isNear(player, GameSettings.SANDWORM_ATTACK_RANGE)) {
            if (canAttack()) {
                face(player);
                attack();
            } else {
                stand();
                face(player);
            }
        } else {
            pursue(player);
        }
    }

    /** Goes under the ground, unless something keeps it from acting. */
    private void dive() {
        stand();
        if (!stateManager.isStunned()) {
            stateManager.endPose();
            stateManager.perform(DIVE);
            makeSound(Sound.SANDWORM_DIVE);
            command = Command.DIVE;
        }
    }

    /** Comes out of the ground: the moment it starts to, it can be reached. */
    private void emerge(Command then) {
        stand();
        stateManager.setStance(null);
        stateManager.perform(EMERGE);
        makeSound(Sound.SANDWORM_EMERGE);
        afterEmerging = then;
        command = Command.EMERGE;
    }

    @Override
    protected Sound getStepSound() {
        return Sound.SANDWORM_BURROW;
    }

    @Override
    protected Sound getAttackSound() {
        return Sound.SANDWORM_BITE;
    }

    @Override
    protected int getAttackCooldown() {
        return GameSettings.SANDWORM_ATTACK_COOLDOWN;
    }

    @Override
    protected Attack getAttack() {
        return new SweepAttack(stats.getAttack(), GameSettings.SANDWORM_ATTACK_RANGE, 0);
    }

    @Override
    public int getWidth() {
        return GameSettings.SANDWORM_WIDTH;
    }

    @Override
    public int getHeight() {
        return GameSettings.SANDWORM_HEIGHT;
    }

    @Override
    public void loadTexture() {
        stateManager.loadTexture("textures/mobs/sandworm", getWidth(), getHeight());
    }

    @Override
    public int getDefense() {
        return GameSettings.SANDWORM_DEFENSE;
    }

    @Override
    public int getMagicResist() {
        return GameSettings.SANDWORM_MAGIC_RESIST;
    }
}
