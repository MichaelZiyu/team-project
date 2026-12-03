# Full Screen Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make the Settings screen's Fullscreen checkbox fill the screen with the game, the way Window size resizes the window.

**Architecture:** The checkbox travels with Apply through the menu's `Settings` to `WindowManager`, which hands the window to the screen's device and records the screen's size in `FRAME_WIDTH`/`FRAME_HEIGHT`; `PanelManager` already copies those into `GameSettings` when a game starts, so the game is unchanged.

**Tech Stack:** Java 26 (JDK 27 locally), Swing, JUnit 5, Maven (`mvn -o`).

**Spec:** `docs/superpowers/specs/2026-12-03-fullscreen-design.md`

## Global Constraints

- No change to game code (`game.*`); only the menu's settings path and `Main`.
- `Settings(FrameSize)` keeps meaning windowed, so existing callers and tests are unchanged.
- Turning full screen off returns to the window size chosen in Settings.
- Build with `JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home`; the suite already has 1 failing test (`PlayerRenderingIntegrationTest`), which must stay the only failure.
- Google Java style, Javadoc on public members, as the course requires.

## Review Focus

- Applying full screen twice in a row, or windowed while already windowed: nothing should change and nothing should throw.
- Changing the window size while full screen: the screen stays full, and the new size is used once full screen is turned off.
- A game started full screen on a screen of an unusual shape (1728 x 1117): it must draw without errors. Task 3 pins this.
- Escape out of a game while full screen: the menus stay full screen (nothing toggles it).
- No screen (headless test runs): nothing in the suite may try to go full screen.

---

### Task 1: The fullscreen choice in Settings

**Files:**
- Modify: `src/main/java/menu/use_case/settings/Settings.java`
- Test: `src/test/java/menu/SettingsFullscreenTest.java` (new)

**Interfaces:**
- Produces: `Settings(FrameSize frameSize, boolean fullscreen)`; `boolean fullscreen()`; `Settings withFullscreen(boolean fullscreen)`; `withFrameSize` keeps `fullscreen`; `Settings(FrameSize)` is `fullscreen == false`.

- [ ] **Step 1: Write the failing tests** in `SettingsFullscreenTest`:
  - `settingsAreWindowedUnlessSaidOtherwise`: `new Settings(new FrameSize(800, 600)).fullscreen()` is false.
  - `theChoiceSurvivesAChangeOfWindowSize`: `new Settings(STANDARD).withFullscreen(true).withFrameSize(WIDE)` has `fullscreen()` true and `frameSize()` WIDE.
  - `theInteractorPassesTheChoiceOnAndReportsIt`: with a `SettingsInteractor` over a recording `SettingsAccess` and sizes `List.of(STANDARD, WIDE)`, executing `new DynamicSettingsCommand(new Settings(WIDE, true))` makes the access receive `fullscreen() == true`, and the result's outcome is `APPLIED` with `appliedSettings().fullscreen()` true.
- [ ] **Step 2: Run** `mvn -o -q test -Dtest=SettingsFullscreenTest`. Expected: compile failure (no `fullscreen()`).
- [ ] **Step 3: Implement** the interface above in `Settings`.
- [ ] **Step 4: Run** `mvn -o -q test -Dtest='SettingsFullscreenTest,SettingsCommandHandlerTest'`. Expected: all pass.
- [ ] **Step 5: Commit** "Let the menu's settings carry the fullscreen choice".

### Task 2: WindowManager fills the screen; the Settings screen and Main use it

**Files:**
- Modify: `src/main/java/menu/WindowManager.java`
- Modify: `src/main/java/menu/view/SettingsMenuPanel.java`
- Modify: `src/main/java/Main.java` (the `SettingsAccess` in `start()`)

**Interfaces:**
- Consumes: Task 1's `Settings`.
- Produces: `WindowManager.setFullscreen(boolean on)`, `boolean isFullscreen()`.

- [ ] **Step 1: Implement `WindowManager`.** Keep the windowed size in two fields set by `setWindowSize`. `setFullscreen(true)`: no-op if already on; `dispose()`, `setUndecorated(true)`, then `frame.getGraphicsConfiguration().getDevice().setFullScreenWindow(frame)`; set `FRAME_WIDTH`/`FRAME_HEIGHT` from the device's bounds. `setFullscreen(false)`: no-op if off; `setFullScreenWindow(null)`, `dispose()`, `setUndecorated(false)`, `setVisible(true)`, then `setWindowSize(windowedWidth, windowedHeight)`. `setWindowSize` while full screen only records the windowed size.
- [ ] **Step 2: Implement the Settings screen.** Make the checkbox a field; Apply sends `appliedSettings.withFrameSize(size).withFullscreen(checkbox.isSelected())`; `onSettingsResult` sets the checkbox from `appliedSettings.fullscreen()`; the `APPLIED` message becomes "Settings applied." and `APPLY_FAILED` "Could not apply the settings."
- [ ] **Step 3: Implement `Main`.** `read()` returns `new Settings(windowed size, window.isFullscreen())`, where the windowed size comes from `WindowManager`; `apply()` calls `setWindowSize`, then `setFullscreen(requested.fullscreen())`.
- [ ] **Step 4: Run** the full suite. Expected: 1 failure, `PlayerRenderingIntegrationTest`.
- [ ] **Step 5: Check by hand** in the running game: tick Fullscreen, Apply, see the menu fill the screen; load `fakeworld`, see the game fill it; Escape; untick, Apply, see the 800 x 600 window come back.
- [ ] **Step 6: Commit** "Fill the screen when Fullscreen is ticked in Settings".

### Task 3: A game at the screen's size

**Files:**
- Test: `src/test/java/game/interactor/ScreenSizedWorldTest.java` (new)

- [ ] **Step 1: Write the test** `aWorldBuiltForAMacScreenDrawsAFrame`: set `GameSettings.FRAME_WIDTH = 1728`, `FRAME_HEIGHT = 1117` (restored in `finally`), start a new `World` (seed 42), tick and take `getSnapshot()` 60 times without an exception, and check the last frame's world layers hold at least one item (the terrain).
- [ ] **Step 2: Run** it. Expected: PASS (no game change is planned; a failure is a finding to report, not to patch around).
- [ ] **Step 3: Commit** "Check that a world built for a full screen draws".

### Task 4: Class diagram

- [ ] **Step 1:** In `uml/sourcefile/InnerCA.drawio`, reset the last pull request's blue (`GameController`'s `keyName` row and border) and add the legend line "In blue: this pull request (full screen)". The changed classes (`Settings`, `SettingsMenuPanel`, `WindowManager`) are not in InnerCA; if `OuterCA.drawio` shows them, mark them there in blue with their new members.
- [ ] **Step 2: Commit** "Show the full screen change in the class diagrams".
