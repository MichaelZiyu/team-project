# New World, Delete World, and Save and Quit Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Players can create a named, seeded world, delete worlds, and leave a game with Save and Quit, which saves it.

**Architecture:** Three new menu use cases (create_world, delete_world, save_world) built like Browse Saves: view → controller → interactor → output boundary → presenter → view model, with file work behind gateway interfaces that `LocalSaveStorage`/`GameStorage` implement. `PanelManager` wires them and asks the game loop to end through a new `GameController.requestExit()`; Escape now opens the M menu.

**Tech Stack:** Java 26 (pom release), Swing, JUnit 5, Maven (`JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home mvn -o`).

**Spec:** `docs/superpowers/specs/2026-12-03-new-world-menu-design.md`

## Global Constraints

- Default world name: `Untitled World`. Duplicates: first free of `NAME`, `NAME (2)`, `NAME (3)`, … compared ignoring case.
- Removed from names: `/ \ : * ? " < > |` and control characters; result trimmed; blank → `Untitled World`.
- Seed: blank → random `long`; whole number fitting a `long` → it; other text → `String.hashCode()`.
- Copy: buttons `Create New World`, `Delete World`, `Randomize seed`, `Create World`, `Back`, `Save and Quit`, `Leave World`; dialog `Delete 'NAME'? This can't be undone.` with `Delete`/`Cancel`; errors `Could not delete that world.`, `Could not create the world.`, `Could not save the world.`; busy label `Creating…`.
- Load World button order: Back · Delete World · Create New World · Load.
- Single-player ID for new worlds: `player1`.
- Course style: Javadoc on public types/methods, JUnit 5, existing package layout (`menu.use_case.*`, `menu.interface_adapter.*`, `menu.view`).

## Review Focus

1. Saving after hosting: remote players must not be written into the save (they'd return as frozen ghosts). → Task 8 test `saveAndQuitAfterHostingLeavesNoOtherPlayersInTheSave`.
2. Saving while the loop runs: save only after the loop has ended. → Task 8 saves from `gameEnded` (Swing thread, after the loop's `finally`); test `saveAndQuitKeepsWhereThePlayerStood`.
3. A name made only of illegal characters (`"///"`) → `Untitled World`. → Task 2 test.
4. Seed text that overflows a long (`"99999999999999999999"`) → treated as text, not a crash. → Task 2 test.
5. Delete with nothing selected / a crafted ID outside the folder (`"../x"`) → refused, no file touched. → Task 4 test.

---

### Task 1: Escape opens the menu; the game ends on request

**Files:**
- Modify: `src/main/java/game/interactor/inputData/PlayerCommand.java` (`"+esc"` → `MENU`)
- Modify: `src/main/java/game/controller/GameControllerBoundary.java`, `GameController.java`
- Test: `src/test/java/game/controller/KeyNameTest.java`, `MenuKeyTest.java`, `GameControllerTest.java`

**Interfaces:**
- Produces: `void GameControllerBoundary.requestExit()` — thread-safe; the loop hands `EXIT` to the world at its next command step and so ends.

- [ ] **Step 1: Update tests.** `KeyNameTest`: Escape's command is `OtherCommandType.MENU`. `MenuKeyTest`: input `{"+m", "+esc"}` opens the menu twice (`menuOpened == 2`); call `controller.requestExit()` before `run` so it returns. `GameControllerTest.testControllerRunsAndExitsOnEscape` → `testControllerRunsAndExitsOnRequest`: input `"+w"`, `requestExit()`, `run` returns within 2 s.
- [ ] **Step 2: Run** `mvn -o -q test -Dtest='KeyNameTest,MenuKeyTest,GameControllerTest'` — FAIL (no `requestExit`).
- [ ] **Step 3: Implement.** Map `"+esc"` to `MENU`. `GameController`: `private volatile boolean exitRequested`; `requestExit()` sets it; `handleCommand()` calls `world.handlePlayerCommand(OtherCommandType.EXIT)` once when set.
- [ ] **Step 4: Run** the same tests — PASS.
- [ ] **Step 5: Commit** "Escape opens the game menu; the game ends when asked".

### Task 2: Name and seed rules

**Files:**
- Create: `src/main/java/menu/use_case/create_world/WorldNames.java`, `Seeds.java`
- Test: `src/test/java/menu/use_case/create_world/WorldNamesTest.java`, `SeedsTest.java`

**Interfaces:**
- Produces: `static String WorldNames.clean(String typed)`; `static String WorldNames.firstFree(String name, Collection<String> taken)`; `static final String WorldNames.DEFAULT = "Untitled World"`; `static long Seeds.parse(String typed, LongSupplier random)`.

- [ ] **Step 1: Tests.** `clean`: `null`/`"  "`/`"///"` → `"Untitled World"`; `"  My:World? "` → `"MyWorld"`; `"a\tb"` → `"ab"`. `firstFree`: (`"Untitled World"`, `[]`) → same; (`"Untitled World"`, `["untitled world"]`) → `"Untitled World (2)"`; (`"A"`, `["A","A (2)"]`) → `"A (3)"`. `parse`: `""` with supplier `() -> 7` → `7`; `"123"` → `123`; `"-5"` → `-5`; `"99999999999999999999"` → `"99999999999999999999".hashCode()`; `"hello"` → `"hello".hashCode()`; `" 42 "` → `42`.
- [ ] **Step 2: Run** `-Dtest='WorldNamesTest,SeedsTest'` — FAIL.
- [ ] **Step 3: Implement** both (pure static, private constructors). Trim before parsing seeds.
- [ ] **Step 4: Run** — PASS.
- [ ] **Step 5: Commit** "Name new worlds and read their seeds".

### Task 3: Create World use case

**Files:**
- Create in `src/main/java/menu/use_case/create_world/`: `CreateWorldInputData.java` (record `String name, String seed`), `CreateWorldInputBoundary.java` (`void execute(CreateWorldInputData)`), `CreateWorldOutputData.java` (sealed: `Ready(String name, long seed)`, `CatalogUnavailable()`), `CreateWorldOutputBoundary.java` (`void present(CreateWorldOutputData)`), `CreateWorldInteractor.java`
- Test: `src/test/java/menu/use_case/create_world/CreateWorldInteractorTest.java`

**Interfaces:**
- Consumes: Task 2; `SaveCatalog.listSaves()`.
- Produces: `CreateWorldInteractor(SaveCatalog catalog, LongSupplier randomSeeds, CreateWorldOutputBoundary output)`.

- [ ] **Step 1: Tests** with a fake catalog listing `fakeworld`, `Untitled World`: input (`""`, `""`), random `() -> 9` → `Ready("Untitled World (2)", 9)`; input (`"Farm"`, `"12"`) → `Ready("Farm", 12)`; catalog throwing `ReadFailure` → `CatalogUnavailable`.
- [ ] **Step 2: Run** — FAIL. **Step 3: Implement** (taken names = each summary's `id().value()`). **Step 4: Run** — PASS.
- [ ] **Step 5: Commit** "Add the Create World use case".

### Task 4: Delete World use case and the file deleter

**Files:**
- Create in `src/main/java/menu/use_case/delete_world/`: `SaveDeleter.java` (`void delete(SaveId id) throws DeleteFailure`, nested `final class DeleteFailure extends Exception`), `DeleteWorldInputBoundary.java` (`void execute(SaveId id)`), `DeleteWorldOutputData.java` (sealed: `Deleted(List<SaveSummary> saves)`, `Failed()`), `DeleteWorldOutputBoundary.java`, `DeleteWorldInteractor.java`
- Modify: `src/main/java/file/LocalSaveStorage.java` (implements `SaveDeleter`)
- Test: `src/test/java/menu/use_case/delete_world/DeleteWorldInteractorTest.java`, `src/test/java/file/LocalSaveStorageDeleteTest.java`

**Interfaces:**
- Produces: `DeleteWorldInteractor(SaveDeleter deleter, SaveCatalog catalog, DeleteWorldOutputBoundary output)`; `LocalSaveStorage.delete(SaveId)`.

- [ ] **Step 1: Tests.** Interactor: deletes then presents `Deleted` with the catalog's new list; deleter failure → `Failed`; re-list failure → `Failed`. Storage (in a `@TempDir`): `a.dat` deleted; missing file → `DeleteFailure`; `new SaveId("../x")` → `DeleteFailure` and a file `x.dat` in the parent survives.
- [ ] **Step 2: Run** — FAIL. **Step 3: Implement**; `LocalSaveStorage.delete` reuses `loadSave`'s inside-the-folder check, `Files.delete`, wraps `IOException`. **Step 4: Run** — PASS.
- [ ] **Step 5: Commit** "Add the Delete World use case".

### Task 5: Save World use case

**Files:**
- Create in `src/main/java/menu/use_case/save_world/`: `SaveWorldInputBoundary.java` (`void execute(String name, World world)`), `SaveWorldOutputData.java` (sealed: `Saved(List<SaveSummary> saves)`, `Failed()`), `SaveWorldOutputBoundary.java`, `SaveWorldInteractor.java`
- Test: `src/test/java/menu/use_case/save_world/SaveWorldInteractorTest.java`

**Interfaces:**
- Consumes: `GamePersistenceBoundary.saveGame(String, World)`, `SaveCatalog`.
- Produces: `SaveWorldInteractor(GamePersistenceBoundary storage, SaveCatalog catalog, SaveWorldOutputBoundary output)`.

- [ ] **Step 1: Tests** with fakes: save called with name and world, then `Saved(list)`; `saveGame` throwing `IllegalStateException` → `Failed`; list failure after a good save → `Saved(List.of())` (it did save).
- [ ] **Step 2: Run** — FAIL. **Step 3: Implement.** **Step 4: Run** — PASS.
- [ ] **Step 5: Commit** "Add the Save World use case".

### Task 6: View models, presenters, controllers

**Files:**
- Modify: `src/main/java/menu/interface_adapter/save_list/SaveListViewModel.java` — add `List<Option> options()`, `addMessageListener(Consumer<String>)`, `setMessage(String)`
- Create: `src/main/java/menu/interface_adapter/new_world/NewWorldViewModel.java` (message + `creating` flag, each with add-listener/set), `CreateWorldController.java` (`create(String name, String seed)`), `CreateWorldPresenter.java`
- Create: `src/main/java/menu/interface_adapter/delete_world/DeleteWorldController.java` (`delete(String selectionKey)`), `DeleteWorldPresenter.java`
- Create: `src/main/java/menu/interface_adapter/save_world/SaveWorldController.java` (`save(String name, World world)`), `SaveWorldPresenter.java`
- Test: `src/test/java/menu/interface_adapter/WorldPresentersTest.java`

**Interfaces:**
- Produces: `CreateWorldPresenter(NewWorldViewModel vm, BiConsumer<String, Long> startNewWorld)` — `Ready` → `vm.setCreating(true)`, `vm.setMessage("")`, `startNewWorld.accept(name, seed)`; `CatalogUnavailable` → `"Could not create the world."`. `DeleteWorldPresenter(SaveListViewModel)` — `Deleted` → options + message `""`; `Failed` → `"Could not delete that world."`. `SaveWorldPresenter(SaveListViewModel)` — `Saved` → options + `""`; `Failed` → `"Could not save the world."`. Options map like `BrowseSavesPresenter` (id value, display name).

- [ ] **Step 1: Tests** for each presenter branch above, asserting view-model values; controllers pass input through (fake boundary).
- [ ] **Step 2: Run** — FAIL. **Step 3: Implement.** **Step 4: Run** — PASS.
- [ ] **Step 5: Commit** "Present creating, deleting and saving worlds".

### Task 7: The screens

**Files:**
- Create: `src/main/java/menu/view/NewWorldPanel.java`
- Modify: `src/main/java/menu/view/SaveMenuPanel.java`, `src/main/java/menu/view/InGameMenu.java`
- Test: `src/test/java/menu/view/NewWorldPanelTest.java`, `SaveMenuButtonsTest.java`, `src/test/java/menu/view/InGameMenuTest.java`

**Interfaces:**
- Produces: `NewWorldPanel(NewWorldViewModel vm, BiConsumer<String, String> onCreate, Runnable onBack)` + `void reset()` (name `Untitled World`, seed empty, message empty, not creating). Same card/background/button style as `SaveMenuPanel` (share `createButton` by making it package-private static in `SaveMenuPanel`).
- Produces: `SaveMenuPanel(SaveListViewModel vm, Consumer<String> onLoad, Runnable onBack, Runnable onCreateNew, Consumer<String> onDelete, Predicate<String> confirmDelete)`; old 3-arg constructor kept (no-op create/delete). Delete World enabled only with a selection and not loading; it calls `onDelete` only if `confirmDelete.test(displayName)` is true. Production confirm: `JOptionPane.showOptionDialog` with options `Delete`/`Cancel`, default Cancel. The panel listens to `vm` messages and shows them on its status line.
- Produces: `InGameMenu(Consumer<Boolean> onMultiplayerToggled, Consumer<Boolean> onDebugToggled, Runnable onClose, Runnable onSaveAndQuit)`; `void setVisiting(boolean)` relabels the button `Leave World`/`Save and Quit`. Existing constructors pass a no-op.

- [ ] **Step 1: Tests.** NewWorldPanel: after `reset()` name is `Untitled World`; Randomize fills a parseable long; Create passes the typed name and seed; `vm.setCreating(true)` → Create text `Creating…` and buttons disabled; message shows. SaveMenuPanel: four buttons in the order Back, Delete World, Create New World, Load; Delete with confirm returning false → `onDelete` not called; true → called with the selection key; with no saves Delete is disabled. InGameMenu: button reads `Save and Quit`, `setVisiting(true)` → `Leave World`, click runs the callback.
- [ ] **Step 2: Run** — FAIL. **Step 3: Implement.** **Step 4: Run** — PASS.
- [ ] **Step 5: Commit** "Add the New World screen and the new Load World and game menu buttons".

### Task 8: Wiring

**Files:**
- Modify: `src/main/java/menu/PanelManager.java`, `src/main/java/Main.java`
- Modify tests: `src/test/java/menu/LoadMenuIntegrationTest.java`, `src/test/java/menu/MultiplayerFlowTest.java` (their `pressEscape` → click the in-game menu's Save and Quit / Leave World)
- Test: `src/test/java/menu/NewWorldFlowTest.java`

**Interfaces:**
- Consumes: everything above.
- `PanelManager` constructor gains the three controllers, `NewWorldViewModel`, and `SaveListViewModel` (it already takes the list); `Main` builds interactors/presenters with `LocalSaveStorage` (catalog + deleter), `GameStorage` (saver) and `ThreadLocalRandom.current()::nextLong`. `CreateWorldPresenter`'s `startNewWorld` is `PanelManager::startNewWorld`, set after construction or via a small setter to break the cycle.

Behaviour to wire:
- NEW_WORLD screen shown → `newWorldPanel.reset()`. Back → `SAVES` if `saveList.options()` non-empty else `TITLE`. Load World's Create New World → `NEW_WORLD`.
- `startNewWorld(name, seed)` → `startGame(new InitializeGameData(false, name, seed, "player1"), name, storage, null, null)`; in `doInBackground`, for a new own world, `storage.saveGame(name, world)` right after `initializeGame`. On failure: `newWorldVm.setMessage("Could not create the world.")`, stay on `NEW_WORLD`. Always `newWorldVm.setCreating(false)` when done.
- In-game menu Save and Quit → `saveOnExit = !visiting; playingController.requestExit()`; `inGameMenu.setVisiting(visiting)` when a game starts. `endGame()` uses `requestExit()` (no fake Escape).
- `gameEnded`: after `stopHosting()`, if `saveOnExit`: `playingWorld.synchronize(new WorldState())` (drops other players), then `saveWorldController.save(playingName, playingWorld)`; then navigate as now.

- [ ] **Step 1: Tests (NewWorldFlowTest, temp save folder via `LocalSaveStorage`/a `GamePersistenceBoundary` writing there):** `createWorldMakesASaveAndStartsIt` (name `Farm`, seed `5` → `Farm.dat` exists, screen `GAME`); `aTakenNameGetsANumber` (`Farm` twice → `Farm (2)`); `saveAndQuitKeepsWhereThePlayerStood` (move player via `setLocation`, Save and Quit → screen `SAVES`, reload `Farm` → same location); `saveAndQuitAfterHostingLeavesNoOtherPlayersInTheSave` (synchronize a remote player in, Save and Quit, reload → registry holds only `player1`); `deleteRemovesTheSave`.
- [ ] **Step 2: Run** — FAIL. **Step 3: Implement.** **Step 4: Run** the new and the two updated integration tests — PASS.
- [ ] **Step 5: Commit** "Wire up creating, deleting and saving worlds".

### Task 9: Diagram, full suite, try it

- [ ] **Step 1:** Add the three use cases, `NewWorldPanel`, `NewWorldViewModel`, `SaveDeleter` and `GameController.requestExit` to `uml/sourcefile/OuterCA.drawio` (menu side), matching how Browse Saves is drawn.
- [ ] **Step 2: Run** `mvn -o -q test` — only the long-known `PlayerRenderingIntegrationTest` failure may remain.
- [ ] **Step 3:** Launch the game and walk through: Create New World → play → Save and Quit → Load it → Delete it.
- [ ] **Step 4: Commit** "Show creating, deleting and saving worlds in the class diagram".
