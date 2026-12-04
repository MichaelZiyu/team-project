# Lightning in multiplayer

## Intent

In a shared world everyone should see the same storm. Time of day and weather are already shared
(the host sends `<timeOfDay>,<WEATHER>` about once a second; visitors apply it), but each computer
decides its own lightning: random gaps, directions and strengths, and each holds a strike until
its own lit-terrain picture is ready. So strikes differ between players. Jimmy: "make sure time of
day, lightning, and weather are synced in multiplayer" — approved the design below ("yes, go
ahead").

## Approach (chosen)

**The host's strikes are shared; visitors follow them.**

- The host's sky becomes `<timeOfDay>,<WEATHER>,<strikes>,<secondsUntilStrike>,<strikeSeed>,<upcomingSeed>`:
  how many strikes it has had, how long until its next one (`Infinity` with no storm), the seed
  its latest flash was planned from, and the seed that plans the next flash (direction, strength,
  strokes). The latest strike's seed lets a visitor that missed a strike between two of its frames
  still end on the host's flash.
- Each flash is planned from a seed of its own, drawn from the lightning's random numbers, so a
  visitor given the seed plans exactly the same flash.
- The host sends its sky every game loop instead of once a second, so a strike reaches visitors
  within a frame or two (about 50 characters a loop).
- A visitor's lightning, once given the host's lightning, stops timing strikes itself. It counts
  down to the host's next strike (so the map paints the lit terrain in time, as now) and strikes
  when the host's count goes up, with the host's flash; like any strike it waits until its lit
  terrain is ready. Strikes the host had before the visitor heard of it are not replayed.
- A sky with only time and weather (two parts) is still applied, without touching lightning.
- One-player games and the server are unchanged (the server passes the sky along untouched).

**Rejected:** giving everyone the same seed and letting each run its own storm: joining mid-storm,
and each machine waiting for its own terrain, would drift them apart within a few strikes.

## Not in this change

Thunder's exact sound (its delay and rumble are still each computer's own, though it plays at the
same strike); visitors' lightning when the host leaves (the visit ends anyway).

## Heads-up

`World.getSky`/`applySky` (Michael's `World`) and `GameController`'s sky timing change.
