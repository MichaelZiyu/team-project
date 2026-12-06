# Hotbar

## Intent

A 9-slot hotbar at the bottom of the game screen, using the textures from Jimmy's screenshot, with
number keys 1–9 choosing the selected slot. Another teammate adds items to the slots later, so
this builds only the slots and the selected index: no hearts, hunger or XP bar, and no items.

## Decisions (Jimmy)

- 9 slots and a selected index only; what a slot holds is the teammate's.
- The selected slot is drawn with the screenshot's leftmost (white) slot texture.
- Keys 1–9 select slots 1–9.

## Approaches

- **A screen-fixed `HotbarScene` scene reading the local player's `Inventory` (chosen).** Same pattern
  as `EntityStatsBars`: a scene drawn over everything, so the state stays in the game model and
  the hotbar shows in full screen.
- A Swing overlay: puts game state in the view, and separate windows vanish in full screen.
- Drawing inside `GameRenderer`: the renderer would have to know about inventories.

## Design

- `Inventory`: `HOTBAR_SIZE = 9`; `getSelectedSlot()` (0–8, starts at 0); `selectSlot(int)`
  ignores anything outside 0–8. Saved with the world, since `Inventory` is `Serializable`.
- `Entity.getInventory()` creates the inventory if missing (it was never created, and old saves
  have none).
- `PlayerCommand.SlotCommandType` `SELECT_SLOT_1`…`SELECT_SLOT_9`, mapped from `"+1"`…`"+9"`,
  each with `slot()` = 0–8. `World.handlePlayerCommand` calls
  `player.getInventory().selectSlot(slot.slot())`.
- `HotbarScene` scene, first in the scene list (drawn last). One screen layer: the bar, then the
  selected frame.
  - Textures (my call): `textures/hud/hotbar` (181×21 texture pixels) and
    `textures/hud/hotbar_selected` (23×23), stored at 2× (362×42, 46×46) so they draw 1:1.
    Slots are 20 texture pixels apart; the frame sits 1 texture pixel left of and above its slot.
  - Bar: centred horizontally, bottom 4 screen px above the window's bottom edge (my call).
  - Frame x = bar x + 40·slot − 2, y = bar y − 2.
  - Old saves get a `HotbarScene` added on load, like `EntityStatsBars`.
- Not sent in multiplayer: nothing about the hotbar is shared.

## Non-goals

Items, item counts, scroll-wheel selection, health/hunger/XP bars.

## Heads-up

Michael: `PlayerCommand`, `World`, `Entity`, `Inventory` change.
