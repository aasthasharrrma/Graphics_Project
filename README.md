# Lumen Labyrinth

**CS4361 Computer Graphics - Team 11**


Lumen Labyrinth is a polished first-person, low-poly 3D puzzle game built in Java with libGDX and OpenGL. Explore a neon-lit maze, collect five Lumen Crystals, unlock the final gate, and reach the exit beacon before the clock keeps climbing.

## Play

Requires **Java 21**. Gradle is included through the wrapper, so nothing else needs to be installed (or import the Gradle project in IntelliJ IDEA).

```bash
./gradlew :desktop:run
```

On Windows use `gradlew.bat :desktop:run`.

| Control | Action |
| --- | --- |
| `W A S D` | Move |
| Mouse | First-person look |
| `Shift` | Sprint |
| `R` | Restart level |
| `H` | Toggle controls hint |
| `Esc` | Release/capture mouse |
| `M` | Mute / unmute sound |
| `F12` | Save a screenshot to `screenshots/` |

Collect all 5 crystals to open the purple gate, then reach the gold beacon. Finish under the **1:45 par** for a three-gem *Lumen Master* rank.

## Build a release

```bash
./gradlew :desktop:dist
```

Creates `desktop/build/dist/LumenLabyrinth-Team11.zip` containing a single runnable `LumenLabyrinth.jar` and double-click launchers for macOS, Windows and Linux. `java -jar LumenLabyrinth.jar` also works on macOS: the launcher relaunches itself with `-XstartOnFirstThread` when needed.

## Test

```bash
./gradlew test
```

Runs the automated level checks (reachability, map bounds, collision grid mapping, balance). See [docs/TEST_PLAN.md](docs/TEST_PLAN.md) for the manual playtest checklist and [docs/BUG_LOG.md](docs/BUG_LOG.md) for tracked bugs.

## Screenshots

| | |
| --- | --- |
| ![First crystal](docs/screenshots/02-first-crystal.png) | ![Overhead view of the maze](docs/screenshots/05-overhead.png) |
| ![Locked gate](docs/screenshots/04-locked-gate.png) | ![Level cleared](docs/screenshots/07-cleared.png) |

Regenerate with `./gradlew :desktop:run -Pcapture=docs/screenshots`.

## Graphics and interaction highlights

- Perspective first-person camera with mouse look and keyboard movement
- Procedural 3D maze built from reusable cube meshes and transformed model instances
- Low-poly emissive crystals, exit beacon, point lights, directional lighting, strong color landmarks, and animated crystal transforms
- Wall collision detection based on the maze grid, crystal proximity pickup, gate state, completion state, and restart loop
- In-game HUD for crystal count, elapsed time, par time, objective state, crosshair, contextual help, and a completion screen with rank, score and best time
- Procedurally synthesised audio: pitched crystal chimes, gate unlock, victory fanfare, footsteps and an ambient loop (`tools/generate_sfx.py`)

## Team 11

- Aastha Sharma - project coordination, integration, HUD/menu, final documentation
- Abhishek Emani - movement, camera, collision, collectible and gate systems
- Amina Omonullaeva - materials, lighting palette, low-poly visual design
- Gabrieal Jimmy - maze layout, gates, player guidance, playtest feedback
- Rithika Reddy Gantla - testing plan, bug tracking, balance, audio/release support
