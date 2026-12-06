# Terraces you jump up and fall down

## Intent

Make the overworld's terraces feel solid, so walking over a hill no longer looks like walking on
flat ground and breaks the 3D look. A character stands at the height of the ground under them;
higher ground is a wall unless they jump onto it; lower ground is a drop they fall down.

## Behaviour (Jimmy's choices)

- **Space jumps.** A jump clears a terrace **one level** higher, never two: jumping while moving
  toward a one-level terrace carries the player up onto it. Space with nothing to climb is a hop in
  place.
- **Walking into higher ground without jumping is blocked**: the walking animation plays, but the
  player does not move that way (they still slide along the edge if also moving along it).
- **Two or more levels higher can never be climbed.**
- **Walking off any edge falls**, however high, with no key needed.
- **The player is drawn at the height of the ground they stand on**, rising and falling through
  hops and drops, and **always stays in the centre of the screen**: the camera follows the player
  as drawn.
- My calls: the hop rises and lands in an arc over about four tenths of a second, using the
  current walking picture (jump sprites can come later); other players are drawn at the height
  of the ground under them.

## Approaches

- **A. Characters have a height of their own, with gravity (chosen).** Each body has an elevation
  (how high its feet are, in pixels) and a vertical speed. Space gives an upward push; gravity pulls
  it down onto the ground under it. A tile can only be walked onto if its ground is no higher than
  the feet, and the jump peaks a little above one terrace (32 px), so it clears one level and never
  two. Walking off an edge means the ground below is lower, so the body falls. One rule covers
  climbing, blocking and falling, and it behaves the same on diagonals, at corners and mid-hop.
- B. Scripted hops: movement stays flat, and a separate step undoes moves into higher ground and
  plays fixed hop and drop animations. Rejected: a special rule for every case, and moving then
  taking the move back tends to jitter at edges.

## Design

- **`PhysicsBody`** gains an elevation and a vertical speed, and a ground to stand on (the
  existing `Ground` height map, levels of 32 px; flat when none is set). Each tick: gravity and
  landing; then the move, axis by axis, with each axis refused if it would put the feet on ground
  higher than they are. `jump()` pushes upward only when standing on the ground. A body below its
  ground (spawning, loading) is lifted onto it.
- **Constants** in `GameSettings`: `GRAVITY` and `JUMP_SPEED`, chosen so the jump peaks about 42 px
  (one terrace and a third) and lasts about 0.4 s.
- **Space** becomes a `JUMP` command in `PlayerCommand`; `World` makes the player jump.
- **Drawing:** `EntityScene` draws each character lifted by its elevation; `World.getSnapshot` centres
  the camera on the player as drawn. Depth sorting uses the lifted position, as the trees already
  do with their ground height.
- **`World`** gives the player, and other players, the map's ground, after a load too.
- **Other players** are moved by their own computers, so they are drawn at the height of the ground
  under them; their own hops are not shared yet.
- **Caves** are side-view and flat: in a cave the player has no ground (elevation 0), and gets it
  back on leaving.

## Constraints

- `PhysicsBody`, `Entity`, `PlayerCommand`, `World` and `EntityScene` are Michael's: the pull request
  needs a heads-up to him. Movement still works as before where the ground is flat.
- Multiplayer's state format is unchanged.

## Not in this change

- Jump sprites; sharing other players' hops; jumping in caves (they have their own climbing).

## Addendum: raised tiles in front hide characters (approved 2026-12-03)

A character on lower ground just behind a raised tile was drawn over it, because the terrain is
painted as one image per chunk, under everyone. Now, each frame, for each character, the tiles in
the rows in front of them (lower world y) whose ground is higher than the character's feet are cut
out of the already-painted chunk image, clipped to where they overlap the character and never below
the character's feet, and drawn back over that character. The cut-outs are sorted with the
characters and trees (`StandingProps`), just after the character they cover, so anyone in front is
still drawn over them. Same pixels, so lighting, flowers and edges match. Rejected: painting the
terrain as separate rows sorted among characters (a big rework of chunk painting for the same
result). Known gap: during a lightning flash the cut-outs show the usual light.
