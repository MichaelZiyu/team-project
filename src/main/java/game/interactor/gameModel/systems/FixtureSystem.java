package game.interactor.gamemodel.systems;

import game.interactor.gamemodel.fixtures.Fixture;
import game.interactor.gamemodel.fixtures.Interactable;
import game.interactor.gamemodel.fixtures.Surface;
import game.interactor.gamemodel.systems.systemboundaries.Collidable;
import game.interactor.gamemodel.systems.systemboundaries.FixtureUser;
import game.interactor.gamemodel.systems.systemboundaries.InteractiveEntity;
import game.interactor.outputdata.commands.PlaceCommand;
import game.interactor.outputdata.commands.SystemCommand;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Decides what happens between entities and the fixtures in the world: who stands on what, and
 * what someone uses when they interact.
 */
final class FixtureSystem {

  /** The fixtures in the world, as they were put there. */
  private final Set<Fixture> fixtures = new LinkedHashSet<>();

  /** The fixtures every computer was told to put in the world, not taken yet. */
  private final List<Fixture> placed = new ArrayList<>();

  void register(Fixture fixture) {
    fixtures.add(fixture);
  }

  void unregister(Fixture fixture) {
    fixtures.remove(fixture);
  }

  /**
   * Lets every surface do what it does to those standing on it whom this computer decides
   * about.
   */
  void tick(Collection<InteractiveEntity> entities) {
    for (Fixture fixture : List.copyOf(fixtures)) {
      if (!(fixture instanceof Surface surface)) {
        continue;
      }
      for (InteractiveEntity entity : entities) {
        if (entity.isLocal() && entity.isCollidable() && surface.isStoodOnBy(entity)) {
          surface.affect(entity);
        }
      }
    }
  }

  /** Returns the fixture someone would use if they interacted now: the nearest within reach. */
  Optional<Fixture> findUsable(Collidable user) {
    if (!user.isCollidable()) {
      return Optional.empty(); // In a cave, nothing of the world is near.
    }
    return fixtures.stream()
        .filter(fixture -> fixture instanceof Interactable usable
            && distance(user, fixture) <= usable.getReach())
        .min(Comparator.comparingDouble(fixture -> distance(user, fixture)));
  }

  /** Lets someone use the nearest fixture within their reach, if there is one. */
  void interact(FixtureUser user) {
    findUsable(user).ifPresent(fixture -> ((Interactable) fixture).interactWith(user));
  }

  /** Puts in the world the fixtures this computer was told to, for the world to take. */
  void execute(List<SystemCommand> commands) {
    for (SystemCommand command : commands) {
      if (command instanceof PlaceCommand place) {
        placed.add(place.fixture().create(place.x(), place.y()));
      }
    }
  }

  /** Returns the fixtures put in the world since this was last asked, for the world to take. */
  List<Fixture> takePlaced() {
    List<Fixture> taken = List.copyOf(placed);
    placed.clear();
    return taken;
  }

  private static double distance(Collidable user, Fixture fixture) {
    double[] feet = user.getLocation();
    double[] foot = fixture.getLocation();
    return Math.hypot(feet[0] - foot[0], feet[1] - foot[1]);
  }

  /** Forgets every fixture. */
  void clear() {
    fixtures.clear();
    placed.clear();
  }
}
