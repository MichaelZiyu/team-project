package menu.use_case.create_world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import menu.use_case.browse_saves.SaveCatalog;
import menu.use_case.save.SaveId;
import menu.use_case.save.SaveSummary;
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
  void blankBoxesMakeANumberedUntitledWorldWithARandomSeed() {
    new CreateWorldInteractor(listing("fakeworld", "Untitled World"), () -> 9L, presented::add)
        .execute(new CreateWorldInputData("", ""));
    assertEquals(List.of(new CreateWorldOutputData.Ready("Untitled World (2)", 9L)), presented);
  }

  @Test
  void aTypedNameAndSeedAreUsed() {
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
