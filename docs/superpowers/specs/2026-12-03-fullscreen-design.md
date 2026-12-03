# Full screen

## Intent

Make the Settings screen's **Fullscreen** checkbox, which is there today but does nothing, fill the
whole screen with the game, the same way the **Window size** choice resizes the window.

## Goals

- Ticking Fullscreen and pressing Apply makes the window fill the screen right away, menus
  included; unticking it and pressing Apply brings back the normal window at the chosen size.
- A game started while full screen is drawn at the screen's own size, so it shows more of the
  world around the player rather than a smaller picture scaled up.
- Nothing in the game itself changes: it already builds itself at whatever size it is given.

## Non-goals

- Switching to or from full screen in the middle of a game (there is no way to reach Settings
  during a game; Escape ends it).
- Scaling a smaller picture up to fill the screen.
- Remembering the choice between runs of the game.
- The Render distance dropdown beside it, which is also not implemented.

## Approaches

1. **Through the menu's settings, like the window size** (chosen). Apply sends the checkbox through
   `Settings` to `WindowManager`, which fills the screen and records its size in
   `FRAME_WIDTH`/`FRAME_HEIGHT`; when a game starts, `PanelManager` already copies those into
   `GameSettings`. Full screen happens at once, menus too, and the menu keeps telling the game its
   size, as it does now.
2. A fullscreen flag in `GameSettings`, read when gameplay starts. Rejected: the menus would stay
   windowed until a game starts, and the game's settings would be steering the menu's window.
3. Scaling a fixed-size picture up to the screen. Rejected: Jimmy wants the view to grow.

## Design

- **`Settings`** (menu use case) gains `fullscreen()` and `withFullscreen(boolean)`. Its existing
  one-argument constructor means windowed, so other callers are unchanged.
- **`SettingsMenuPanel`** keeps the checkbox as a field; Apply sends the chosen window size and
  the checkbox together; the checkbox shows the applied setting when the screen opens or after
  Apply, as the window size choice does.
- **`SettingsInteractor`** is unchanged: it still checks the window size, which full screen keeps
  for when it is turned off again.
- **`WindowManager`** gains `setFullscreen(boolean)`. On: the window loses its title bar and the
  screen's device makes it its full-screen window; `FRAME_WIDTH`/`FRAME_HEIGHT` become the
  screen's size. Off: the device lets go of it, the title bar comes back, and the window returns
  to the window size chosen in Settings. Changing the title bar needs the window hidden for a
  moment, which Swing requires.
- **`Main`**'s settings hookup reads and applies the fullscreen choice alongside the window size.

## Constraints

- `Settings`, `SettingsMenuPanel`, `WindowManager` and `Main` are Henry's; the pull request needs a
  heads-up to him.
- On a Mac, Java reports the screen in points (1728 x 1117 on Jimmy's laptop), and the game is
  drawn at that size; Java takes care of the sharper Retina pixels.

## Left to the builder

- Tests: `Settings` and the interactor carry the choice; a world built at an unusual size (such
  as 1728 x 1117) draws a frame without trouble. `WindowManager` needs a screen, so its tests are
  skipped where there is none, as the project's other window tests are.
- The class diagram, per the team's policy.
