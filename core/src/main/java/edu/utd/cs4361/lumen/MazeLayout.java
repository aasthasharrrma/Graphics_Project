package edu.utd.cs4361.lumen;

import java.util.ArrayDeque;

/**
 * Pure-Java description of the level: the tile map, landmark cells and the
 * grid/world coordinate mapping. It has no libGDX dependencies so it can be
 * unit tested without opening a window or an OpenGL context.
 */
public final class MazeLayout {
    /** World-space width of one maze cell. */
    public static final float CELL = 4f;

    /** '#' wall, '.' floor, 'S' spawn, 'E' exit beacon (behind the final gate). */
    public static final String[] MAP = {
        "###############",
        "#S....#.......#",
        "#.###.#.#####.#",
        "#...#.#...#...#",
        "###.#.###.#.###",
        "#...#.....#...#",
        "#.#####.#####.#",
        "#.....#.....#.#",
        "#.###.#####.#.#",
        "#.#...#.....#.#",
        "#.###.#.#####.#",
        "#.....#.......#",
        "#############E#"
    };

    /** Crystal cells as {x, z} pairs, in suggested collection order. */
    public static final int[][] CRYSTALS = {{3, 1}, {9, 3}, {7, 5}, {3, 9}, {11, 11}};

    /** Cyan guide-lamp cells as {x, z} pairs. */
    public static final int[][] TORCHES = {{1, 2}, {1, 3}, {3, 3}, {5, 5}, {7, 7}, {9, 9}, {11, 11}};

    private MazeLayout() { }

    public static int width() { return MAP[0].length(); }
    public static int depth() { return MAP.length; }

    public static char tile(int x, int z) {
        if (z < 0 || z >= depth() || x < 0 || x >= width()) return '#';
        return MAP[z].charAt(x);
    }

    public static boolean isWall(int x, int z) { return tile(x, z) == '#'; }

    /** World X of the centre of grid column {@code x}. */
    public static float worldX(int x) { return (x - width() / 2f) * CELL + CELL / 2f; }

    /** World Z of the centre of grid row {@code z}. */
    public static float worldZ(int z) { return (z - depth() / 2f) * CELL + CELL / 2f; }

    /** Inverse of {@link #worldX}: the grid column containing world X. */
    public static int gridX(float x) { return (int) Math.floor(x / CELL + width() / 2f); }

    /** Inverse of {@link #worldZ}: the grid row containing world Z. */
    public static int gridZ(float z) { return (int) Math.floor(z / CELL + depth() / 2f); }

    /** True if the world-space point (x, z) lies inside a wall or outside the map. */
    public static boolean solidAt(float x, float z) { return isWall(gridX(x), gridZ(z)); }

    /** Finds the first cell containing {@code tile}, as {x, z}, or null. */
    public static int[] find(char tile) {
        for (int z = 0; z < depth(); z++) {
            int x = MAP[z].indexOf(tile);
            if (x >= 0) return new int[]{x, z};
        }
        return null;
    }

    /**
     * Breadth-first search over walkable cells. Returns the number of steps
     * from (sx, sz) to (tx, tz), or -1 if the target is unreachable.
     */
    public static int pathLength(int sx, int sz, int tx, int tz) {
        int[][] dist = new int[depth()][width()];
        for (int[] row : dist) java.util.Arrays.fill(row, -1);
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        dist[sz][sx] = 0;
        queue.add(new int[]{sx, sz});
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            if (c[0] == tx && c[1] == tz) return dist[tz][tx];
            for (int[] s : steps) {
                int nx = c[0] + s[0], nz = c[1] + s[1];
                if (!isWall(nx, nz) && dist[nz][nx] < 0) {
                    dist[nz][nx] = dist[c[1]][c[0]] + 1;
                    queue.add(new int[]{nx, nz});
                }
            }
        }
        return -1;
    }
}
