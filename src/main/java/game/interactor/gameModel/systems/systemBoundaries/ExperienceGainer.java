package game.interactor.gameModel.systems.systemBoundaries;

/** Something rewarded with experience for killing. */
public interface ExperienceGainer extends InteractiveEntity {

    /** Rewards it for killing another. */
    void gainExp(int amount);
}
