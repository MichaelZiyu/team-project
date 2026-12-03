# In-Game Menu Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Press M in a game for a pop-up with an Activate multiplayer toggle and a green/red connection dot; remove multiplayer from the save screen.

**Architecture:** M becomes a `MENU` command in `PlayerCommand`; `GameController` hands it to the menus through an `onMenu` callback. `PanelManager` lays a new `InGameMenu` panel over the game panel, moves the keyboard to it and back, and owns the server connection that used to live on the save screen.

**Tech Stack:** Java 26 (JDK 27 locally), Swing, JUnit 5, Maven (`mvn -o`).

**Spec:** `docs/superpowers/specs/2026-12-03-ingame-menu-design.md`

## Global Constraints

- Status text, exactly: "Connecting…" and "Could not connect to the server."; the toggle's label "Activate multiplayer".
- Dot: green while connected, red otherwise (including while connecting).
- M or Escape closes the pop-up; while it is open, Escape does not leave the game.
- The game keeps running while the pop-up is open.
- Leaving the game closes any connection.
- Build with `JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home`; the suite's only existing failure is `PlayerRenderingIntegrationTest`.

## Review Focus

- Holding W when pressing M: the player must stop, not keep walking while the keyboard is with the pop-up. Task 3 pins this.
- The connection attempt finishing after the player has left the game: it must be closed, not left open.
- Turning the toggle off while still connecting: the attempt's connection must be closed when it arrives.
- Pressing M rapidly: the pop-up opens and closes cleanly, never twice.
- The server unreachable: red dot, the failure line, and the toggle back off so it can be tried again.

---

### Task 1: M reaches the menus through the controller

**Files:**
- Modify: `src/main/java/game/interactor/inputData/PlayerCommand.java`
- Modify: `src/main/java/game/controller/GameController.java`
- Test: `src/test/java/game/controller/MenuKeyTest.java` (new)

**Interfaces:**
- Produces: `PlayerCommand.OtherCommandType.MENU`; `"+m"` maps to it. `GameController(GameWorldBoundary, GameRendererBoundary, InputBuffer, Runnable onGameExit, Runnable onMenu)`; the 3- and 4-argument constructors pass `() -> {}` for `onMenu`.

- [ ] **Step 1: Write the failing tests** in `MenuKeyTest`:
  - `mOpensTheMenu`: `PlayerCommand.getCommand("+" + GameController.keyName(KeyEvent.VK_M))` is `OtherCommandType.MENU`.
  - `theControllerHandsTheMenuKeyToTheMenusNotTheWorld`: a controller over a new `World` (seed 42) with input `TestInputFactory.createInput(new String[] {"+m", "+esc"})`, an `onMenu` counting its calls, and `run()` on the test thread; after `SwingUtilities.invokeAndWait(() -> {})`, the count is 1 and the world has ended (Escape still works).
- [ ] **Step 2: Run** `mvn -o -q test -Dtest=MenuKeyTest`. Expected: compile failure (no `MENU`).
- [ ] **Step 3: Implement** the interfaces above. In `handleLocalCommand`, a `MENU` command runs `SwingUtilities.invokeLater(onMenu)` and is not passed to the world.
- [ ] **Step 4: Run** `mvn -o -q test -Dtest='MenuKeyTest,KeyNameTest,GameControllerTest'`. Expected: all pass.
- [ ] **Step 5: Commit** "Hand the M key to the menus through the game controller".

### Task 2: The pop-up panel

**Files:**
- Create: `src/main/java/menu/view/InGameMenu.java`
- Test: `src/test/java/menu/InGameMenuTest.java` (new)

**Interfaces:**
- Produces: `InGameMenu(Consumer<Boolean> onMultiplayerToggled, Runnable onClose)` extends `JPanel`; nested `enum Connection { OFF, CONNECTING, CONNECTED, FAILED }`; `void showConnection(Connection state)`; package-private `Color dotColour()`, `String statusText()`, `boolean isToggleOn()`, and `void toggle()` (as a click would) for tests. M and Escape, pressed while the pop-up has the keyboard, run `onClose`.

- [ ] **Step 1: Write the failing tests** in `InGameMenuTest`:
  - `switchingTheToggleReportsIt`: `toggle()` calls `onMultiplayerToggled` with `true`, then with `false`.
  - `connectedShowsAGreenDot`: after `showConnection(CONNECTED)`, `dotColour()` is green (green channel above red), `isToggleOn()` true, `statusText()` "".
  - `failingShowsRedAndSaysSoAndTurnsTheToggleOff`: after `showConnection(FAILED)`, red dot, `statusText()` "Could not connect to the server.", `isToggleOn()` false.
  - `connectingIsStillRed`: `showConnection(CONNECTING)` gives red and "Connecting…".
  - `mAndEscapeClose`: the panel's `WHEN_ANCESTOR_OF_FOCUSED_COMPONENT` input map binds `KeyStroke.getKeyStroke(KeyEvent.VK_M, 0)` and `VK_ESCAPE` to actions that, when run, call `onClose`.
- [ ] **Step 2: Run** `mvn -o -q test -Dtest=InGameMenuTest`. Expected: compile failure.
- [ ] **Step 3: Implement** `InGameMenu`, in the other menus' colours (`new Color(34, 41, 55)` card, light text): a title "Game menu", the toggle with its label, the dot (a small painted circle), the status line, and a hint "M or Esc to close".
- [ ] **Step 4: Run** `mvn -o -q test -Dtest=InGameMenuTest`. Expected: PASS.
- [ ] **Step 5: Commit** "Add the in-game menu panel".

### Task 3: PanelManager shows it and owns the connection; the save screen loses multiplayer

**Files:**
- Modify: `src/main/java/menu/PanelManager.java`
- Modify: `src/main/java/menu/view/SaveMenuPanel.java`
- Test: `src/test/java/menu/SaveMenuMultiplayerGoneTest.java` (new)
- Test: `src/test/java/menu/HeldKeysTest.java` (new)

**Interfaces:**
- Consumes: Task 1's `GameController` 5-argument constructor; Task 2's `InGameMenu`.
- Produces: `SaveMenuPanel(SaveListViewModel, Consumer<String> onLoad, Runnable onBack)`; `PanelManager`'s constructor is unchanged. New package-private `menu.HeldKeys implements KeyListener` with `List<KeyEvent> releases(Component source)`: release events for the keys currently held.

- [ ] **Step 1: Write the failing tests:**
  - `SaveMenuMultiplayerGoneTest.theSaveScreenHasNoMultiplayerButton`: a `SaveMenuPanel` built with the 3-argument constructor holds no `JButton` whose text is "Multiplayer".
  - `HeldKeysTest.keysStillHeldAreReleasedAndOthersAreNot`: after `keyPressed` W, `keyPressed` D, `keyReleased` D, `releases(source)` holds exactly one `KEY_RELEASED` event, for `VK_W`.
- [ ] **Step 2: Run** `mvn -o -q test -Dtest='SaveMenuMultiplayerGoneTest,HeldKeysTest'`. Expected: compile failure.
- [ ] **Step 3: Implement `SaveMenuPanel`**: remove the Multiplayer button, the status label, `showMultiplayerStatus`, and the `onMultiplayer` parameter.
- [ ] **Step 4: Implement `HeldKeys`**: tracks pressed key codes; `releases` makes one `KEY_RELEASED` event per held key and forgets them.
- [ ] **Step 5: Implement `PanelManager`**:
  - The game screen becomes a `JLayeredPane` holding the `GamePanel` (filling it) and the `InGameMenu` (centred, hidden, above).
  - `GameController` is built with `onMenu` toggling the pop-up. Opening it offers `HeldKeys.releases(panel)` into the game's `InputBuffer`, shows it and gives it the keyboard; closing it hides it and gives the keyboard back to the game panel.
  - The connection code moves from the save screen to the pop-up's toggle: on → `CONNECTING`, then `CONNECTED` or `FAILED`; off → close and `OFF`. An attempt finishing after the toggle went off, or after the game ended, is closed.
  - Leaving the game (its exit callback) closes the connection and hides the pop-up. The screen listener that left multiplayer on leaving the save screen is removed.
- [ ] **Step 6: Run** the full suite. Expected: 1 failure, `PlayerRenderingIntegrationTest`.
- [ ] **Step 7: Check by hand**: load `fakeworld`; hold W and press M (the player stops); toggle on (the dot goes green, or red with the failure line if the server is down); M closes; M opens; Escape closes; Escape leaves the game.
- [ ] **Step 8: Commit** "Show the in-game menu over the game and move multiplayer into it".

### Task 4: Class diagram

- [ ] **Step 1:** In `uml/sourcefile/InnerCA.drawio`, reset full screen's blue (the `fs-*` group), add `InGameMenu` and `HeldKeys` (new, filled blue), and mark `GameController` (new constructor, `MENU`), `PanelManager` and `SaveMenuPanel` as changed; legend "In blue: this pull request (in-game menu)".
- [ ] **Step 2: Commit** "Show the in-game menu in the class diagram".
