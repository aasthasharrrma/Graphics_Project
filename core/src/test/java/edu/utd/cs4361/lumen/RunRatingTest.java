package edu.utd.cs4361.lumen;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RunRatingTest {
    @Test void starThresholds() {
        assertEquals(3, RunRating.stars(60));
        assertEquals(3, RunRating.stars(105));
        assertEquals(2, RunRating.stars(106));
        assertEquals(2, RunRating.stars(180));
        assertEquals(1, RunRating.stars(181));
    }

    @Test void optimalRouteIsAchievableForThreeStars() {
        // 95 cells * 4 units at 4.5 units/s walking ~= 84 s; must fit under the 3-star time.
        float walkSeconds = 95 * MazeLayout.CELL / 4.5f;
        assertEquals(3, RunRating.stars(walkSeconds));
    }

    @Test void scoreRewardsSpeedAndNeverDropsBelowBase() {
        assertEquals(2500, RunRating.score(0));
        assertTrue(RunRating.score(90) > RunRating.score(150));
        assertEquals(1000, RunRating.score(300));
        assertEquals(1000, RunRating.score(900));
    }

    @Test void clockFormatting() {
        assertEquals("00:00", RunRating.clock(0));
        assertEquals("01:45", RunRating.clock(105.9f));
        assertEquals("12:03", RunRating.clock(723));
    }
}
