package menu.usecase.createworld;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import menu.usecase.browsesaves.SaveCatalog;
import menu.usecase.save.SaveId;
import menu.usecase.save.SaveSummary;
import org.junit.jupiter.api.Test;

class CreateWorldInteractorTest {

  private final List<CreateWorldOutputData> presented = new ArrayList<>();

  private static SaveCatalog listing(String... names) {
    return () -> {
      List<SaveSummary> saves = new ArrayList<>();
      for (String name : names) {
        saves.add(new SaveSummary(new SaveId(name), name));
      }
      return saves;
    };
  }

  @Test
  void blankBoxesMakeNumberedUntitledWorldWithRandomSeed() {
    new CreateWorldInteractor(listing("fakeworld", "Untitled World"), () -> 9L, presented::add)
        .execute(new CreateWorldInputData("", ""));
    assertEquals(List.of(new CreateWorldOutputData.Ready("Untitled World (2)", 9L)), presented);
  }

  @Test
  void typedNameAndSeedAreUsed() {
    new CreateWorldInteractor(listing("fakeworld"), () -> 9L, presented::add)
        .execute(new CreateWorldInputData("Farm", "12"));
    assertEquals(List.of(new CreateWorldOutputData.Ready("Farm", 12L)), presented);
  }

  @Test
  void anUnreadableSaveFolderStopsTheWorldBeingMade() {
    SaveCatalog broken = () -> {
      throw new SaveCatalog.ReadFailure(new java.io.IOException("no"));
    };
    new CreateWorldInteractor(broken, () -> 9L, presented::add)
        .execute(new CreateWorldInputData("Farm", "12"));
    assertEquals(List.of(new CreateWorldOutputData.CatalogUnavailable()), presented);
  }
}
