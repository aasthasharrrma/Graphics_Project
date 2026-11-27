# Lumen Labyrinth

**CS4361 Computer Graphics - Team 11**

Lumen Labyrinth is a polished first-person, low-poly 3D puzzle game built in Java with libGDX and OpenGL. Explore a neon-lit maze, collect five Lumen Crystals, unlock the final gate, and reach the exit beacon before the clock keeps climbing.

## Play

Requires **Java 21**.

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

Collect all 5 crystals to open the purple gate, then reach the gold beacon.

## Graphics and interaction highlights

- Perspective first-person camera with mouse look and keyboard movement
- Procedural 3D maze built from reusable cube meshes and transformed model instances
- Low-poly emissive crystals, exit beacon, point lights, directional lighting, strong color landmarks, and animated crystal transforms
- Wall collision detection based on the maze grid, crystal proximity pickup, gate state, completion state, and restart loop
- In-game HUD for crystal count, elapsed time, objective state, crosshair, contextual help, and a completion screen

## Team 11

- Aastha Sharma - project coordination, integration, HUD/menu, final documentation
- Abhishek Emani - movement, camera, collision, collectible and gate systems
- Amina Omonullaeva - materials, lighting palette, low-poly visual design
- Gabrieal Jimmy - maze layout, gates, player guidance, playtest feedback
- Rithika Reddy Gantla - testing plan, bug tracking, balance, audio/release support
