package menu.usecase.deleteworld;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import menu.usecase.browsesaves.SaveCatalog;
import menu.usecase.save.SaveId;
import menu.usecase.save.SaveSummary;
import org.junit.jupiter.api.Test;

class DeleteWorldInteractorTest {

  private final List<DeleteWorldOutputData> presented = new ArrayList<>();
  private final List<SaveId> deleted = new ArrayList<>();
  private final List<SaveSummary> remaining =
      List.of(new SaveSummary(new SaveId("b"), "b"));

  @Test
  void deletingPresentsTheSavesLeft() {
    new DeleteWorldInteractor(deleted::add, () -> remaining, presented::add)
        .execute(new SaveId("a"));
    assertEquals(List.of(new SaveId("a")), deleted);
    assertEquals(List.of(new DeleteWorldOutputData.Deleted(remaining)), presented);
  }

  @Test
  void deleteThatFailsIsPresentedAsFailed() {
    SaveDeleter broken = id -> {
      throw new SaveDeleter.DeleteFailure(new IOException("no"));
    };
    new DeleteWorldInteractor(broken, () -> remaining, presented::add).execute(new SaveId("a"));
    assertEquals(List.of(new DeleteWorldOutputData.Failed()), presented);
  }

  @Test
  void savesThatCannotBeReadAfterwardsArePresentedAsFailed() {
    SaveCatalog broken = () -> {
      throw new SaveCatalog.ReadFailure(new IOException("no"));
    };
    new DeleteWorldInteractor(deleted::add, broken, presented::add).execute(new SaveId("a"));
    assertEquals(List.of(new DeleteWorldOutputData.Failed()), presented);
  }
}
