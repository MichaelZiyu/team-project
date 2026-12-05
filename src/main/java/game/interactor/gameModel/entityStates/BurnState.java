package game.interactor.gameModel.entityStates;

import game.settings.GameSettings;

/**
 * Being on fire: the entity loses one hp every {@link GameSettings#BURN_TICKS_PER_HP} ticks, and
 * runs about in a panic, faster than it can otherwise, whatever it is asked to do. Now and then it
 * chooses again whether to run on the way it goes or off some way at random. It can neither act
 * nor raise a shield.
 */
public final class BurnState extends StatusState {
    private static final long serialVersionUID = 1L;

    /** The way it runs: across, 1 for right, and up or down, -1 for up; null until it starts. */
    private int[] way;

    /** How many ticks until it chooses again which way to run. */
    private int choosingTicks;

    public BurnState(int durationTicks) {
        super(durationTicks);
    }

    @Override
    public boolean isHarmful() {
        return true;
    }

    @Override
    public double getHpLossPerTick() {
        return 1.0 / GameSettings.BURN_TICKS_PER_HP;
    }

    @Override
    public boolean preventsActing() {
        return true;
    }

    @Override
    public boolean preventsShielding() {
        return true;
    }

    @Override
    public double getRunningBoost() {
        return GameSettings.BURN_RUNNING_BOOST;
    }

    @Override
    public int[] drive(Direction facing) {
        if (way == null) {
            way = new int[] {facing.x(), -facing.y()};
        }
        if (choosingTicks <= 0) {
            if (Math.random() < 0.5) {
                way = randomWay();
            }
            choosingTicks = GameSettings.BURN_CHOOSING_TICKS / 2
                    + (int) (Math.random() * GameSettings.BURN_CHOOSING_TICKS);
        }
        choosingTicks--;
        return way.clone();
    }

    /** Returns one of the eight ways, at random. */
    private static int[] randomWay() {
        int[] way;
        do {
            way = new int[] {(int) (Math.random() * 3) - 1, (int) (Math.random() * 3) - 1};
        } while (way[0] == 0 && way[1] == 0);
        return way;
    }

    @Override
    public String getTexturePath() {
        return "textures/status/burn";
    }
}
