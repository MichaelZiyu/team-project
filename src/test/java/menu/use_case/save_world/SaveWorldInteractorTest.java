package menu.use_case.save_world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import game.data.GamePersistenceBoundary;
import game.interactor.World;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import menu.use_case.browse_saves.SaveCatalog;
import menu.use_case.save.SaveId;
import menu.use_case.save.SaveSummary;
import org.junit.jupiter.api.Test;

class SaveWorldInteractorTest {

  private final List<SaveWorldOutputData> presented = new ArrayList<>();
  private final List<String> savedNames = new ArrayList<>();
  private final List<World> savedWorlds = new ArrayList<>();
  private final World world = new World(null, null);
  private final List<SaveSummary> saves = List.of(new SaveSummary(new SaveId("Farm"), "Farm"));

  private final GamePersistenceBoundary storage = new GamePersistenceBoundary() {
    @Override
    public World loadGame(String filename) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void saveGame(String filename, World saved) {
      savedNames.add(filename);
      savedWorlds.add(saved);
    }
  };

  @Test
  void theWorldIsSavedUnderItsNameAndTheSavesArePresented() {
    new SaveWorldInteractor(storage, () -> saves, presented::add).execute("Farm", world);
    assertEquals(List.of("Farm"), savedNames);
    assertSame(world, savedWorlds.get(0));
    assertEquals(List.of(new SaveWorldOutputData.Saved(saves)), presented);
  }

  @Test
  void aSaveThatFailsIsPresentedAsFailed() {
    GamePersistenceBoundary broken = new GamePersistenceBoundary() {
      @Override
      public World loadGame(String filename) {
        throw new UnsupportedOperationException();
      }

      @Override
      public void saveGame(String filename, World saved) {
        throw new IllegalStateException("disk full");
      }
    };
    new SaveWorldInteractor(broken, () -> saves, presented::add).execute("Farm", world);
    assertEquals(List.of(new SaveWorldOutputData.Failed()), presented);
  }

  @Test
  void savesThatCannotBeListedAfterASaveStillCountAsSaved() {
    SaveCatalog unreadable = () -> {
      throw new SaveCatalog.ReadFailure(new IOException("no"));
    };
    new SaveWorldInteractor(storage, unreadable, presented::add).execute("Farm", world);
    assertEquals(List.of(new SaveWorldOutputData.Saved(List.of())), presented);
  }
}
