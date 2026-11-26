# Lumen Labyrinth — Bug Log

Maintained by Rithika Reddy Gantla. Every bug found in playtesting goes here
with steps to reproduce, the cause and the fix commit. Severity: **High**
blocks finishing the level or crashes; **Med** clearly wrong but playable;
**Low** polish.

| # | Bug | Severity | Status |
| --- | --- | --- | --- |
| 1 | Game crashed on launch on macOS (GLFW not on main thread) | High | Fixed (`f1cbf6f`) |
| 2 | WASD ignored until the mouse was captured | High | Fixed (`66de547`) |
| 3 | Collision grid off by half a cell — player walked into walls on one side and was blocked early on the other | High | Fixed (`9d361f3`), regression test added |
| 4 | Crystal pickup radius measured from eye height, so pickups felt inconsistent | Med | Fixed (`abaaad0`) |
| 5 | Only 5 of 13 point lights rendered — crystal glows and 3 guide lamps gave no light | Med | Fixed (this branch) |
| 6 | HUD stretched / misplaced after resizing the window | Med | Fixed (this branch) |
| 7 | Player kept walking after Cmd+Tab away while holding a key | Med | Fixed (this branch) |
| 8 | Diagonal movement ~41% faster than straight | Low | Fixed (this branch) |
| 9 | Looking up/down tilted less than the pitch value (72° clamp only reached ~44°) | Low | Fixed (this branch) |
| 10 | Right Shift did not sprint | Low | Fixed (this branch) |
| 11 | 9 gate-bar objects plus matrices allocated every frame (GC stutter risk on long runs) | Low | Fixed (this branch) |
| 12 | Win check used 3D distance from eye height to the floor-level beacon | Low | Fixed (this branch) |

## Details for this round of fixes

**#5 Point-light limit.** libGDX's `DefaultShader.Config` defaults to
`numPointLights = 5`. The level adds 13 (exit, 7 lamps, 5 crystals) and the
extras were silently dropped — the first 5 added were the exit and 4 lamps, so
*none* of the crystal lights were active. Fix: build the `ModelBatch` with a
`DefaultShaderProvider` whose config allows 16 point lights.

**#6 HUD on resize.** `SpriteBatch` keeps the projection from the window size
at startup. `drawHud()` now gives both the `ShapeRenderer` and the
`SpriteBatch` the same orthographic projection for the current size each frame.

**#7 Stuck keys.** Keys are tracked in an `IntSet` from key events (needed for
reliable macOS input). If a key is released while another app has focus, no
`keyUp` arrives. `DesktopLauncher` now registers a window listener that calls
`LumenLabyrinth.releaseInput()` on focus loss or minimise.

**#8 Diagonal speed.** Forward + strafe vectors were added without
normalising. Movement is now clamped to the walk/sprint speed.

**#9 Pitch.** The camera set `direction.y = sin(pitch)` but left the
horizontal part at length 1. It is now scaled by `cos(pitch)` so the view angle
matches the pitch exactly.

## How to report a bug

Open a GitHub issue (or add a row above) with: what you did, what you expected,
what happened, and your OS/Java version. Tag it `bug` and the severity.
