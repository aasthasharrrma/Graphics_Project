# Lumen Labyrinth — Test Plan

Owner: Rithika Reddy Gantla (testing, bug tracking, balance, audio, release)

This plan covers what we check before every merge to `main` and before the
in-class demo. It has two parts: automated tests that run in seconds, and a
manual playtest checklist for things only a person can judge (feel, visuals,
sound).

## 1. Automated tests

Run from the project root:

```bash
./gradlew test
```

`core/src/test/java/edu/utd/cs4361/lumen/MazeLayoutTest.java` checks the level
data in `MazeLayout` without opening a window:

| Test | What it protects against |
| --- | --- |
| `mapIsRectangularAndEnclosed` | Ragged rows or a gap in the outer wall that lets the player walk off the map |
| `exactlyOneSpawnAndOneExit` | Missing / duplicated `S` or `E` after someone edits the maze |
| `landmarksSitOnWalkableTiles` | A crystal or lamp accidentally placed inside a wall |
| `everyCrystalAndTheExitAreReachableFromSpawn` | An unwinnable level (BFS from spawn to every goal) |
| `gridMappingRoundTripsAcrossTheWholeCell` | Regression of the collision grid offset bug fixed on Nov 25 |
| `outsideTheMapCountsAsSolid` | Escaping the level through the map bounds |
| `routeLengthStaysInBalancedRange` | Maze edits that make a run too short or too long for a demo |

Rule: **any change to `MAP`, `CRYSTALS` or `TORCHES` must pass `./gradlew test`
before it is pushed.**

## 2. Manual playtest checklist

Run `./gradlew :desktop:run` and go through each line. Mark ✅ / ❌ and log any
❌ in [BUG_LOG.md](BUG_LOG.md).

### Launch and onboarding
- [ ] Game window opens on macOS without a crash (the `-XstartOnFirstThread` JVM flag is applied)
- [ ] Welcome card is visible; mouse is not captured yet
- [ ] Clicking the window captures the mouse; `Esc` releases it; `H` hides the guide

### Movement and camera
- [ ] `W A S D` and arrow keys move in the direction the camera faces
- [ ] Moving diagonally is not faster than moving straight
- [ ] Either `Shift` key sprints
- [ ] Mouse look is smooth; looking straight up/down is clamped (no flipping)
- [ ] Sliding along a wall works; the player cannot clip through wall corners
- [ ] Holding a key while the window loses focus does not leave the player "stuck" moving

### Gameplay loop
- [ ] Walking over each of the 5 crystals collects it exactly once (counter goes 1→5)
- [ ] Each pickup plays a chime; the pitch rises with every crystal
- [ ] Locked purple gate blocks the exit until all 5 crystals are collected
- [ ] Collecting the 5th crystal opens the gate, plays the unlock sound and the HUD switches to the gold objective
- [ ] Reaching the gold beacon shows "LABYRINTH CLEARED", stops the timer and shows the rating
- [ ] `R` fully resets: crystals return, gate closes, timer resets to 00:00, player at spawn

### HUD, visuals and audio
- [ ] HUD text stays sharp and in the right place after resizing the window
- [ ] All crystal and lamp glows are visible (none missing because of the light limit)
- [ ] Ambient hum loops without a click; footsteps only play while moving
- [ ] `M` mutes / unmutes every sound
- [ ] Game still runs (silently) on a machine with no audio device

### Performance
- [ ] Steady frame rate while walking for 2+ minutes (no growing stutter)

## 3. Balance targets

Shortest full route (spawn → 5 crystals in order → exit) is **95 cells ≈ 380
world units**, about **85 seconds** at walking speed. Our target for a
first-time player who has to explore is 2–3 minutes. The completion rating is
tuned around those two numbers (re-check them after peer playtests):

| Rating | Time |
| --- | --- |
| ★★★ Lumen Master | ≤ 1:45 |
| ★★ Pathfinder | ≤ 3:00 |
| ★ Explorer | anything slower |

## 4. Demo-day checklist
- [ ] Pull latest `main`, run `./gradlew test` and `./gradlew :desktop:dist`
- [ ] Launch the packaged jar once on the presentation laptop
- [ ] Volume checked, notifications off, mouse plugged in
- [ ] Backup: screen recording of a full run in case of hardware issues
