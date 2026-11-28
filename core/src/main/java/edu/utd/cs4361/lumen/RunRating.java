package edu.utd.cs4361.lumen;

/**
 * Completion rating and speed bonus.
 *
 * <p>Tuned from the shortest full route (95 cells, roughly 85 s at walking
 * speed) and a 2–3 minute target for first-time players who must explore. See
 * docs/TEST_PLAN.md, "Balance targets".</p>
 */
public final class RunRating {
    public static final float THREE_STAR_SECONDS = 105f; // 1:45
    public static final float TWO_STAR_SECONDS = 180f;   // 3:00
    private static final int BASE_SCORE = 1000, MAX_TIME_BONUS = 1500;
    private static final float BONUS_WINDOW_SECONDS = 300f;

    private RunRating() { }

    /** 3, 2 or 1 stars for a completed run of the given length. */
    public static int stars(float seconds) {
        if (seconds <= THREE_STAR_SECONDS) return 3;
        if (seconds <= TWO_STAR_SECONDS) return 2;
        return 1;
    }

    public static String title(int stars) {
        switch (stars) {
            case 3: return "LUMEN MASTER";
            case 2: return "PATHFINDER";
            default: return "EXPLORER";
        }
    }

    /** Base points plus a time bonus that shrinks linearly to zero at 5:00. */
    public static int score(float seconds) {
        float t = Math.max(0f, Math.min(1f, seconds / BONUS_WINDOW_SECONDS));
        return BASE_SCORE + Math.round(MAX_TIME_BONUS * (1f - t));
    }

    public static String clock(float seconds) {
        int s = (int) seconds;
        return String.format("%02d:%02d", s / 60, s % 60);
    }
}
