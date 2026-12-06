# Terrace Cover Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Raised tiles in front of a character on lower ground are drawn over that character.

**Architecture:** `TerraceCover` (terrain render) cuts the hiding tiles' pixels out of the painted chunk images. `StandingProps` gains `coverings(List<Standing>)`; `GameMapScene` implements it with `TerraceCover`; `EntityScene` passes each character's drawn item and elevation and sorts the coverings just after their character.

**Tech Stack:** Java 26, Maven (`mvn -o`), JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-03-terrace-jumps-design.md` (Addendum)

## Global Constraints

- Tiles 64 px, levels 32 px, chunks 16 tiles (1024 px); chunk items: x = middle, y = bottom edge = chunk's bottom; image may be taller than 1024.
- A tile (bx, by) at level h hides a character standing on row r with elevation e when by < r, h·32 > e, and its top edge by·64 + h·32 + 64 is above the character's drawn feet.
- A covering's left edge is exact: item x = left + width / 2 (the renderer uses left = x − width / 2).

## Review Focus

1. A character straddling two tile columns: each column cut separately.
2. A chunk not painted yet: no covering, no crash.
3. A character in a jump above the tile's level: not covered.
4. Two characters, one in front of the other: the front one is not covered by the back one's covering.
5. A raised tile two or more rows in front (high terrace): still found.

---

### Task 1: `TerraceCover` cuts the hiding tiles out of the chunk images

**Files:** Create `src/main/java/game/interactor/gameModel/terrain/render/TerraceCover.java`; Test `src/test/java/game/interactor/gameModel/terrain/render/TerraceCoverTest.java`.

**Interfaces:** Produces `static List<RenderableItem> TerraceCover.over(RenderableItem character, double elevation, Ground heights, List<RenderableItem> chunkImages)`.

- [ ] Tests (one 1024×1088 chunk at x 512, bottom 0, pixels encoding their position; 40×60 character): `coversACharacterBehindARaisedTile` (row 0 at level 1, character at x 100, feet y 70, e 0 → one item 40×26 at (100, 70) whose pixels match the chunk's); `notWhenStandingAsHigh` (e 32, drawn y 102 → none); `notWhenJumpingAbove` (drawn y 110, e 40 → none); `notByLevelGround` (none); `findsHighTerracesFurtherInFront` (row 0 level 3, feet y 150 → one item, y 150, height 10); `eachColumnSeparately` (character at x 64 straddling columns 0 and 1, both level 1 → two items, widths 20 and 20); `nothingWithoutAPaintedChunk`.
- [ ] Run `mvn -o -q test -Dtest=TerraceCoverTest` → compile failure; implement; run → pass; commit "Cut raised tiles in front of a character out of the painted terrain".

### Task 2: Coverings are drawn over their characters

**Files:** Modify `StandingProps.java` (`record Standing(RenderableItem item, double elevation)`, `default List<Prop> coverings(List<Standing> characters)` returning none), `GameMap.java` (override with `TerraceCover` over `chunks.items()` after the water), `Entities.java` (collect standings, add coverings with each covering's depth = its character's y, after the characters so the stable sort keeps it in front). Test: `EntitiesGroundTest.coveringsAreDrawnJustOverTheirCharacter` (fake props: a covering for the back character is drawn after it and before a character in front).

- [ ] Test → fail → implement → pass; full suite `mvn -o test` (only `PlayerRenderingIntegrationTest` fails); commit "Hide characters behind raised tiles in front of them".
