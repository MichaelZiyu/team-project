# Terrace Jumps Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Characters stand at the height of the terrace under them: higher ground blocks them unless they jump one level, and they fall off edges.

**Architecture:** `PhysicsBody` gets an elevation, a vertical speed and a `Ground`; its tick moves axis by axis, refusing moves onto ground higher than the feet, then applies gravity. `EntityScene` hands every character the map's ground and draws them lifted by their elevation; `World` maps Space to a jump and centres the camera on the player as drawn.

**Tech Stack:** Java 26, Maven (`mvn -o`), JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-03-terrace-jumps-design.md`

## Global Constraints

- One level = `Ground.STEP_PX` = 32 px; tiles are `Ground.BLOCK_PX` = 64 px; feet tile = `Ground.tileAt(x)`, `Ground.tileAt(y)`.
- `GameSettings.GRAVITY = 0.6`, `GameSettings.JUMP_SPEED = 7.5` (px/tick): peak ≈ 43 px (> 32, < 64), airtime ≈ 25 ticks ≈ 0.4 s.
- A body that is not collidable (in a cave) ignores its ground: elevation 0, nothing blocks it.
- Multiplayer state format unchanged; elevation and vertical speed are transient (not saved).
- Known failing test, not ours: `PlayerRenderingIntegrationTest`.

## Review Focus

1. Spawning or loading onto high ground: the body is lifted onto it at once, never stuck below.
2. Knockback or a collision push toward a cliff higher than the feet is refused on that axis.
3. Leaving a cave onto a terrace: back on the ground at once, not falling from 0.
4. Diagonal walking into a wall slides along it (the other axis still moves).
5. Holding Space in mid-air does not jump again (no double jump).

---

### Task 1: Bodies stand on the ground, climb only by jumping, and fall

**Files:**
- Modify: `src/main/java/game/interactor/gameModel/entities/PhysicsBody.java`
- Modify: `src/main/java/game/settings/GameSettings.java`
- Test: `src/test/java/game/interactor/gameModel/entities/PhysicsBodyGroundTest.java`

**Interfaces:**
- Produces: `void PhysicsBody.setGround(Ground ground)` (null = flat); `double getElevation()` (px the feet are above height 0); `void jump()`; `protected void settle()` (gravity and landing only, for bodies moved by `setLocation`).

- [ ] **Step 1: Write the failing tests** with a 40×40 test body and a ground that is level 0 for blockX < 1 and level 1 (or 2) from blockX ≥ 1:
  `standsOnFlatGroundAtZero`; `isLiftedOntoHighGroundAtOnce` (placed at x=100 on level 1 → elevation 32 after one tick); `higherGroundBlocksWalking` (at x=60, velocity (2,0), 10 ticks → x stays < 64, elevation 0); `slidesAlongAWall` (velocity (2,2) → y grows, x < 64); `aJumpClimbsOneLevel` (jump then walk right → ends at elevation 32, x > 64); `aJumpNeverClimbsTwo` (level-2 ground → x stays < 64); `peakClearsOneLevelOnly` (max elevation over a hop in [33, 63], lands at 0 within 30 ticks); `noJumpInTheAir` (jump, tick 3, jump again → still lands within 30 ticks of the first); `walksOffAnEdgeAndFalls` (start on level 1 at x=70, velocity (−2,0) → reaches elevation 0); `knockbackCannotClimb` (knockBack(200,0) at x=40 → x < 64); `inACaveTheGroundIsIgnored` (`setCollidable(false)` on high ground → elevation 0 and walking right passes 64).
- [ ] **Step 2: Run** `mvn -o -q test -Dtest=PhysicsBodyGroundTest` — Expected: compile failure.
- [ ] **Step 3: Implement.** In `tick()`: total dx/dy as now (velocity·coefficient + push + knockback share), apply x then y, each only if `groundPx(newX, newY) <= elevation + 1e-9`; then `settle()`. `settle()`: if ignoring ground, elevation = 0, speed 0; else if elevation < ground → elevation = ground, speed 0; else if in the air or rising → speed −= GRAVITY, elevation += speed, land at ground. `jump()` only when not ignoring ground and elevation == ground.
- [ ] **Step 4: Run** — Expected: all pass; `PhysicsSystemTest` still passes.
- [ ] **Step 5: Commit** "Stand bodies on the terraces: climb one level by jumping, fall off edges".

### Task 2: Space jumps, and everyone stands on the map

**Files:**
- Modify: `src/main/java/game/interactor/inputData/PlayerCommand.java` (`JUMP` in `OtherCommandType`, `"+space"`)
- Modify: `src/main/java/game/interactor/World.java` (`case JUMP -> player.jump()`; ground for entities in new and loaded worlds; camera)
- Modify: `src/main/java/game/interactor/gameModel/scene/Entities.java` (`standOn(Ground)`, applied in `addEntity`; draw lifted)
- Modify: `src/main/java/game/interactor/gameModel/entities/RemotePlayer.java` (`tick` calls `settle()`)
- Modify: `src/main/java/game/interactor/gameModel/scene/EntityStatsBars.java` (bar lifted)
- Test: `src/test/java/game/interactor/WorldJumpTest.java`, `src/test/java/game/interactor/gameModel/scene/EntitiesGroundTest.java`

**Interfaces:**
- Consumes: Task 1.
- Produces: `Entities.standOn(Ground ground)`; `PlayerCommand.OtherCommandType.JUMP`.

- [ ] **Step 1: Write the failing tests** — `EntitiesGroundTest`: `drawsCharactersLiftedByTheirGround` (entity on a level-1 ground → drawn item y = location y + 32 after a tick); `newcomersGetTheGround` (standOn first, then addEntity → lifted). `WorldJumpTest`: `spaceHopsAndLands` (new world, "+space", ticks → player elevation rises above 30 then returns to where it started); `theCameraFollowsThePlayerAsDrawn` (mid-hop, the player's drawn item stays at the same screen position as before the hop, via `GameRenderer.toScreen`, or: snapshot camera y = location y + elevation); `aLoadedWorldStandsOnItsGround` (save/load round trip through `GameStorage(tempDir)` → `getPlayerElevation()` equals the elevation before saving after one tick).
- [ ] **Step 2: Run** `mvn -o -q test -Dtest='EntitiesGroundTest,WorldJumpTest'` — Expected: compile failure.
- [ ] **Step 3: Implement** the files above; `World.getPlayerElevation()` accessor for tests; World calls `entities().standOn(map.ground())` in both branches of `initialize`.
- [ ] **Step 4: Run** — Expected: pass; full suite `mvn -o test` — Expected: only `PlayerRenderingIntegrationTest` fails.
- [ ] **Step 5: Commit** "Jump with Space, and stand everyone on the terraces".
