package edu.utd.cs4361.lumen;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Automated level checks run with {@code ./gradlew test}. */
class MazeLayoutTest {

    @Test void mapIsRectangularAndEnclosed() {
        int w = MazeLayout.width();
        for (String row : MazeLayout.MAP) assertEquals(w, row.length(), "every row must be the same width");
        for (int x = 0; x < w; x++) {
            assertTrue(MazeLayout.isWall(x, 0), "top border open at x=" + x);
            char bottom = MazeLayout.tile(x, MazeLayout.depth() - 1);
            assertTrue(bottom == '#' || bottom == 'E', "bottom border open at x=" + x);
        }
        for (int z = 0; z < MazeLayout.depth(); z++) {
            assertTrue(MazeLayout.isWall(0, z), "left border open at z=" + z);
            assertTrue(MazeLayout.isWall(w - 1, z), "right border open at z=" + z);
        }
    }

    @Test void exactlyOneSpawnAndOneExit() {
        int spawns = 0, exits = 0;
        for (String row : MazeLayout.MAP) for (char c : row.toCharArray()) { if (c == 'S') spawns++; if (c == 'E') exits++; }
        assertEquals(1, spawns);
        assertEquals(1, exits);
    }

    @Test void landmarksSitOnWalkableTiles() {
        for (int[] c : MazeLayout.CRYSTALS) assertFalse(MazeLayout.isWall(c[0], c[1]), "crystal inside wall at " + c[0] + "," + c[1]);
        for (int[] t : MazeLayout.TORCHES) assertFalse(MazeLayout.isWall(t[0], t[1]), "torch inside wall at " + t[0] + "," + t[1]);
    }

    @Test void everyCrystalAndTheExitAreReachableFromSpawn() {
        int[] s = MazeLayout.find('S'), e = MazeLayout.find('E');
        for (int[] c : MazeLayout.CRYSTALS)
            assertTrue(MazeLayout.pathLength(s[0], s[1], c[0], c[1]) > 0, "crystal unreachable at " + c[0] + "," + c[1]);
        assertTrue(MazeLayout.pathLength(s[0], s[1], e[0], e[1]) > 0, "exit unreachable");
    }

    @Test void gridMappingRoundTripsAcrossTheWholeCell() {
        // Regression test for the collision grid offset bug: every point inside a
        // cell, not just its centre, must map back to that cell.
        float half = MazeLayout.CELL / 2f - 0.001f;
        for (int z = 0; z < MazeLayout.depth(); z++) for (int x = 0; x < MazeLayout.width(); x++) {
            float cx = MazeLayout.worldX(x), cz = MazeLayout.worldZ(z);
            for (float ox : new float[]{-half, 0, half}) for (float oz : new float[]{-half, 0, half}) {
                assertEquals(x, MazeLayout.gridX(cx + ox));
                assertEquals(z, MazeLayout.gridZ(cz + oz));
            }
        }
    }

    @Test void outsideTheMapCountsAsSolid() {
        float far = MazeLayout.CELL * 100;
        assertTrue(MazeLayout.solidAt(far, 0));
        assertTrue(MazeLayout.solidAt(0, -far));
    }

    @Test void routeLengthStaysInBalancedRange() {
        // Balance guard: a full run (spawn -> each crystal in order -> exit) should stay
        // long enough to explore but short enough for a ~2 minute demo.
        int[] s = MazeLayout.find('S'), e = MazeLayout.find('E');
        int total = 0, px = s[0], pz = s[1];
        for (int[] c : MazeLayout.CRYSTALS) { total += MazeLayout.pathLength(px, pz, c[0], c[1]); px = c[0]; pz = c[1]; }
        total += MazeLayout.pathLength(px, pz, e[0], e[1]);
        assertTrue(total >= 30 && total <= 120, "route length " + total + " cells is out of the balanced range");
    }
}
