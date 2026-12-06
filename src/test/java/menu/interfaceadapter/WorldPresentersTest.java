package menu.interfaceadapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.interactor.World;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import menu.interfaceadapter.deleteworld.DeleteWorldController;
import menu.interfaceadapter.deleteworld.DeleteWorldPresenter;
import menu.interfaceadapter.newworld.CreateWorldController;
import menu.interfaceadapter.newworld.CreateWorldPresenter;
import menu.interfaceadapter.newworld.NewWorldViewModel;
import menu.interfaceadapter.savelist.SaveListViewModel;
import menu.interfaceadapter.saveworld.SaveWorldController;
import menu.interfaceadapter.saveworld.SaveWorldPresenter;
import menu.usecase.createworld.CreateWorldInputData;
import menu.usecase.createworld.CreateWorldOutputData;
import menu.usecase.deleteworld.DeleteWorldOutputData;
import menu.usecase.save.SaveId;
import menu.usecase.save.SaveSummary;
import menu.usecase.saveworld.SaveWorldOutputData;
import org.junit.jupiter.api.Test;

class WorldPresentersTest {

  private final List<SaveSummary> saves = List.of(new SaveSummary(new SaveId("Farm"), "Farm"));
  private final List<SaveListViewModel.Option> options =
      List.of(new SaveListViewModel.Option("Farm", "Farm"));

  @Test
  void readyWorldIsStarted() {
    NewWorldViewModel screen = new NewWorldViewModel();
    screen.setMessage("old");
    List<Object> started = new ArrayList<>();
    new CreateWorldPresenter(screen, (name, seed) -> started.add(name + "/" + seed))
        .present(new CreateWorldOutputData.Ready("Farm", 5L));
    assertEquals(List.of("Farm/5"), started);
    assertTrue(screen.isCreating());
    assertEquals("", screen.message());
  }

  @Test
  void worldThatCannotBeMadeSaysSo() {
    NewWorldViewModel screen = new NewWorldViewModel();
    new CreateWorldPresenter(screen, (name, seed) -> {})
        .present(new CreateWorldOutputData.CatalogUnavailable());
    assertEquals("Could not create the world.", screen.message());
    assertFalse(screen.isCreating());
  }

  @Test
  void theNewWorldViewModelTellsItsListeners() {
    NewWorldViewModel screen = new NewWorldViewModel();
    AtomicReference<String> message = new AtomicReference<>();
    AtomicReference<Boolean> creating = new AtomicReference<>();
    screen.addMessageListener(message::set);
    screen.addCreatingListener(creating::set);
    assertEquals("", message.get());
    assertEquals(false, creating.get());
    screen.setMessage("hi");
    screen.setCreating(true);
    assertEquals("hi", message.get());
    assertEquals(true, creating.get());
  }

  @Test
  void deletedWorldLeavesTheRestListed() {
    SaveListViewModel list = new SaveListViewModel();
    list.setMessage("old");
    new DeleteWorldPresenter(list).present(new DeleteWorldOutputData.Deleted(saves));
    assertEquals(options, list.options());
    assertEquals("", list.message());
  }

  @Test
  void worldThatCannotBeDeletedSaysSo() {
    SaveListViewModel list = new SaveListViewModel();
    new DeleteWorldPresenter(list).present(new DeleteWorldOutputData.Failed());
    assertEquals("Could not delete that world.", list.message());
  }

  @Test
  void savedWorldIsListed() {
    SaveListViewModel list = new SaveListViewModel();
    List<String> messages = new ArrayList<>();
    list.addMessageListener(messages::add);
    new SaveWorldPresenter(list).present(new SaveWorldOutputData.Saved(saves));
    assertEquals(options, list.options());
    assertEquals(List.of("", ""), messages);
  }

  @Test
  void worldThatCannotBeSavedSaysSo() {
    SaveListViewModel list = new SaveListViewModel();
    new SaveWorldPresenter(list).present(new SaveWorldOutputData.Failed());
    assertEquals("Could not save the world.", list.message());
  }

  @Test
  void theControllersPassWhatTheyAreGiven() {
    List<Object> received = new ArrayList<>();
    new CreateWorldController(received::add).create("Farm", "5");
    new DeleteWorldController(received::add).delete("Farm");
    World world = new World(null, null);
    new SaveWorldController((name, saved) -> received.add(name)).save("Farm", world);
    assertEquals(List.of(new CreateWorldInputData("Farm", "5"), new SaveId("Farm"), "Farm"),
        received);
  }
}
