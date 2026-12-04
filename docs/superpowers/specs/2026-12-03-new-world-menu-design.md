# New World, Delete World, and Save and Quit

## Intent

Today the game can load a world but never saves one, and there is no way to make a new one: the
New World screen is a placeholder, and Escape quits without saving. This makes the game playable
from scratch and keeps progress:

- **Load World** gets **Create New World** and **Delete World** buttons.
- The placeholder **New World** screen becomes a real menu: a world name, a seed with a
  **Randomize seed** button, and **Create World** / **Back**.
- Quitting a game moves from Escape to a **Save and Quit** button in the in-game (M) menu, which
  saves the world and returns to Load World.

## Decisions (Jimmy)

- Modify the existing New World screen (`ScreenId.NEW_WORLD`) rather than adding one.
- The world name is the save file's name and defaults to **Untitled World**.
- A name already used by a save gets ` (2)`, ` (3)`, … added: the first free one.
- Load World has four buttons. Order (my call): **Back · Delete World · Create New World · Load**.
- **Approach A**: built like Henry's Browse Saves: view → controller → use case interactor →
  output boundary → presenter → view model, with file work behind a gateway interface.

## Behaviour

### Load World

- **Create New World** opens the New World menu, its boxes reset (name "Untitled World", seed
  empty).
- **Delete World** (enabled only when a save is selected) asks in a dialog:
  "Delete 'NAME'? This can't be undone." with **Delete** and **Cancel**. Delete removes the
  `.dat` file and refreshes the list. If the list is now empty, the screen stays on Load World,
  showing "No saved worlds found." (my call: do not jump to New World after a delete). If the
  delete fails, the status line says "Could not delete that world."

### New World

```
┌───────────── New World ─────────────┐
│ World name  [Untitled World       ] │
│ Seed        [            ] [Randomize seed] │
│                     [Back] [Create World]   │
│ (status line for errors)                    │
└─────────────────────────────────────┘
```

- Same look as Load World (background, card, button style).
- **Randomize seed** fills the seed box with a random `long`.
- **Back** returns to Load World if there are saves, otherwise to the title screen (my call; the
  game already sends players with no saves straight to New World).
- **Create World**:
  - **Name**: trimmed; characters not allowed in file names (`/ \ : * ? " < > |` and control
    characters) are removed; blank becomes "Untitled World". Then the first free of `NAME`,
    `NAME (2)`, `NAME (3)`, … is taken (compared ignoring case, since macOS file names ignore it).
  - **Seed**: blank → random; a whole number that fits a `long` → that number; any other text →
    its `String.hashCode()` (my call, the way Minecraft treats word seeds).
  - The world is saved straight away under that name, then the game starts in it. Saving first
    means a new world exists even if the game is quit some other way.
  - While it starts, Create World shows "Creating…" and the buttons are disabled; a failure shows
    "Could not create the world." and stays on the screen.

### In-game menu and Escape

- The M menu gets a **Save and Quit** button under the toggles.
- For a visitor in someone else's world, the button reads **Leave World** and leaves without
  saving, back to the Multiplayer screen, as Escape does now.
- **Escape** no longer quits: in a game it opens and closes the M menu, like M. (`"+esc"` maps
  to `MENU` instead of `EXIT` in `PlayerCommand`; heads-up to Michael.)
- Save and Quit stops the game loop first, then saves on the Swing thread once the loop has
  ended, so a half-finished tick is never written. Then multiplayer hosting stops (as now), and
  Load World opens with a **refreshed** list. If the save fails, Load World's status line says
  "Could not save the world." (the game still ends).

## Structure (Approach A)

New use cases in `menu.use_case`, each with input boundary, interactor, output boundary and output
data; controllers and presenters in `menu.interface_adapter`:

- **create_world**: input (typed name, typed seed). Uses `SaveCatalog` to find the free name and a
  `SeedSource` (random numbers, so tests can fix them). Output: the chosen name and seed, or a
  failure. The presenter starts the game through a callback on `PanelManager` (which already owns
  starting games) and writes errors to a New World view model.
- **delete_world**: input (save ID). Uses a new `SaveCatalog.delete(SaveId)`, then re-lists.
  Output: the new list, or a failure; the presenter updates `SaveListViewModel` and the status.
- **save_world**: input (save name, the world through `GamePersistenceBoundary.saveGame`). Output:
  saved or failed; the presenter refreshes the list and opens Load World.

Gateway changes:

- `SaveCatalog` gains `boolean exists(String name)` (or reuse `listSaves`) and
  `void delete(SaveId id)`; `LocalSaveStorage` implements them, keeping its check that the path
  stays inside the save folder.
- Creating the empty new world for its first save goes through the same path as starting a game:
  `InitializeGameData(false, name, seed, "player1")` builds it, then `save_world` writes it.

`PanelManager` wires the new screens and gives the game a way to end on request (Save and Quit),
replacing the Escape exit. `FileManager.saveWorld`/`loadSave` (unused) are left alone.

## Tests

- Unit: name cleaning and numbering (blank, illegal characters, `(2)` after `(1)`-less name,
  case-insensitive clash, `NAME (2)` already taken → `(3)`); seed parsing (blank, number,
  overflow, text); each interactor with a fake catalog/storage, success and failure.
- Presenter tests on the view models.
- Integration: create → appears in the list → load → move → Save and Quit → load again keeps the
  position; delete removes the file.

## Non-goals

- Saving when the window is closed with the red button, or autosaving.
- Renaming worlds, world thumbnails, or seed display in Load World.
- Moving saves out of `src/main/resources/saves`.
- Fixing the old `sample.dat` (separate, tiny).

## Heads-up

- Henry: his menus (`SaveMenuPanel`, `PanelManager`, `SaveCatalog`, `LocalSaveStorage`,
  `Main` wiring) change.
- Michael: `"+esc"` now maps to `MENU`; `EXIT` is still there but triggered by the menu.
