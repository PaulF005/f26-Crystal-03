package com.crystal.kip.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.crystal.kip.domain.Game;
import com.crystal.kip.domain.GameProgress;
import com.crystal.kip.domain.GameSession;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Plain unit tests (no Spring, no database) for the dashboard math.
 */
class DashboardStatsServiceTest {

    // A fixed "today" so the tests don't depend on when they run.
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 31);

    private static GameSession sessionAt(String instant) {
        return new GameSession().completedAt(Instant.parse(instant));
    }

    @Test
    void streakIsZeroWithNoSessions() {
        assertThat(DashboardStatsService.calculateStreak(List.of(), TODAY)).isZero();
    }

    @Test
    void multipleGamesOnSameDayCountOnce() {
        // 10am and 3pm Eastern on Oct 31 (EDT is UTC-4)
        List<GameSession> sessions = List.of(sessionAt("2026-10-31T14:00:00Z"), sessionAt("2026-10-31T19:00:00Z"));
        assertThat(DashboardStatsService.calculateStreak(sessions, TODAY)).isEqualTo(1);
    }

    @Test
    void streakStillCountsIfLastPlayedYesterday() {
        List<GameSession> sessions = List.of(sessionAt("2026-10-30T16:00:00Z"), sessionAt("2026-10-29T16:00:00Z"));
        assertThat(DashboardStatsService.calculateStreak(sessions, TODAY)).isEqualTo(2);
    }

    @Test
    void streakBreaksAfterAMissedDay() {
        // Played Oct 31 and Oct 29, skipped Oct 30.
        List<GameSession> sessions = List.of(sessionAt("2026-10-31T16:00:00Z"), sessionAt("2026-10-29T16:00:00Z"));
        assertThat(DashboardStatsService.calculateStreak(sessions, TODAY)).isEqualTo(1);
    }

    @Test
    void lateNightGameUsesEasternDateNotUtcDate() {
        // 11:30pm Eastern on Oct 30 is already Oct 31 in UTC.
        // It should count as yesterday.
        List<GameSession> sessions = List.of(sessionAt("2026-10-31T03:30:00Z"));

        assertThat(DashboardStatsService.calculateStreak(sessions, TODAY)).isEqualTo(1);
        assertThat(DashboardStatsService.calculateStreak(sessions, LocalDate.of(2026, 11, 1))).isZero();
    }

    @Test
    void streakCountsConsecutiveDaysAcrossSpringDaylightSavingTransition() {
        LocalDate today = LocalDate.of(2026, 3, 9);

        // Eastern time changes from UTC-5 to UTC-4 on March 8.
        List<GameSession> sessions = List.of(
            sessionAt("2026-03-08T04:30:00Z"), // March 7, 11:30pm EST
            sessionAt("2026-03-09T03:30:00Z"), // March 8, 11:30pm EDT
            sessionAt("2026-03-09T04:30:00Z") // March 9, 12:30am EDT
        );

        assertThat(DashboardStatsService.calculateStreak(sessions, today)).isEqualTo(3);
    }

    @Test
    void streakCountsRepeatedFallDaylightSavingHourOnlyOnce() {
        LocalDate today = LocalDate.of(2026, 11, 2);

        // Eastern time changes from UTC-4 to UTC-5 on November 1.
        List<GameSession> sessions = List.of(
            sessionAt("2026-10-31T04:30:00Z"), // Oct 31, 12:30am EDT
            sessionAt("2026-11-01T05:30:00Z"), // Nov 1, 1:30am EDT
            sessionAt("2026-11-01T06:30:00Z"), // Nov 1, 1:30am EST
            sessionAt("2026-11-02T04:30:00Z"), // Nov 1, 11:30pm EST
            sessionAt("2026-11-02T05:30:00Z") // Nov 2, 12:30am EST
        );

        assertThat(DashboardStatsService.calculateStreak(sessions, today)).isEqualTo(3);
    }

    @Test
    void weeklyPlaysCountsCompletionsInLastSevenCalendarDays() {
        List<GameSession> sessions = List.of(
            sessionAt("2026-10-25T15:00:00Z"), // first day included
            sessionAt("2026-10-31T14:00:00Z"),
            sessionAt("2026-10-31T19:00:00Z"), // second game today counts too
            sessionAt("2026-10-24T15:00:00Z"), // too old
            sessionAt("2026-11-01T16:00:00Z") // future date
        );

        assertThat(DashboardStatsService.calculateWeeklyPlays(sessions, TODAY)).isEqualTo(3);
    }

    @Test
    void weeklyPlaysIgnoresUnfinishedSessionsAndUsesEasternTime() {
        List<GameSession> sessions = List.of(
            sessionAt("2026-10-25T03:30:00Z"), // Oct 24 Eastern, too old
            sessionAt("2026-11-01T03:30:00Z"), // Oct 31 Eastern, included
            new GameSession() // incomplete
        );

        assertThat(DashboardStatsService.calculateWeeklyPlays(sessions, TODAY)).isEqualTo(1);

        assertThat(DashboardStatsService.calculateWeeklyPlays(List.of(), TODAY)).isZero();
    }

    @Test
    void weeklyPlaysUsesCalendarBoundariesAcrossSpringDaylightSavingTransition() {
        LocalDate today = LocalDate.of(2026, 3, 14);

        // The seven-day window includes March 8 through March 14.
        // This window contains 167 hours because of daylight saving time.
        List<GameSession> sessions = List.of(
            sessionAt("2026-03-08T04:59:59Z"), // March 7, excluded
            sessionAt("2026-03-08T05:00:00Z"), // March 8, included
            sessionAt("2026-03-08T07:30:00Z"), // March 8, included
            sessionAt("2026-03-15T03:59:59Z"), // March 14, included
            sessionAt("2026-03-15T04:00:00Z"), // March 15, excluded
            new GameSession() // incomplete
        );

        assertThat(DashboardStatsService.calculateWeeklyPlays(sessions, today)).isEqualTo(3);
    }

    @Test
    void weeklyPlaysUsesCalendarBoundariesAcrossFallDaylightSavingTransition() {
        LocalDate today = LocalDate.of(2026, 11, 7);

        // The seven-day window includes November 1 through November 7.
        // This window contains 169 hours because of daylight saving time.
        List<GameSession> sessions = List.of(
            sessionAt("2026-11-01T03:59:59Z"), // Oct 31, excluded
            sessionAt("2026-11-01T04:00:00Z"), // Nov 1, included
            sessionAt("2026-11-01T05:30:00Z"), // Nov 1, 1:30am EDT
            sessionAt("2026-11-01T06:30:00Z"), // Nov 1, 1:30am EST
            sessionAt("2026-11-08T04:59:59Z"), // Nov 7, included
            sessionAt("2026-11-08T05:00:00Z"), // Nov 8, excluded
            new GameSession() // incomplete
        );

        assertThat(DashboardStatsService.calculateWeeklyPlays(sessions, today)).isEqualTo(4);
    }

    private static GameSession playedGame(long gameId, String name, String completedAt) {
        return new GameSession().game(new Game().id(gameId).name(name)).completedAt(Instant.parse(completedAt));
    }

    @Test
    void favoriteGameIsMostFrequentlyCompletedGame() {
        List<GameSession> sessions = List.of(
            playedGame(2L, "Choose the Outcome", "2026-10-31T15:00:00Z"),
            playedGame(1L, "Fact or Fiction?", "2026-10-30T15:00:00Z"),
            playedGame(1L, "Fact or Fiction?", "2026-10-29T15:00:00Z"),
            new GameSession().game(new Game().id(2L).name("Choose the Outcome"))
        );

        assertThat(DashboardStatsService.calculateFavoriteGame(sessions)).isEqualTo("Fact or Fiction?");
    }

    @Test
    void favoriteGameTieGoesToMostRecentlyCompleted() {
        // Same count, but sessions are supplied newest first.
        List<GameSession> sessions = List.of(
            playedGame(2L, "Choose the Outcome", "2026-10-31T15:00:00Z"),
            playedGame(1L, "Fact or Fiction?", "2026-10-30T15:00:00Z")
        );

        assertThat(DashboardStatsService.calculateFavoriteGame(sessions)).isEqualTo("Choose the Outcome");
    }

    @Test
    void favoriteGameIsNullWithNoCompletedGame() {
        assertThat(DashboardStatsService.calculateFavoriteGame(List.of())).isNull();

        assertThat(DashboardStatsService.calculateFavoriteGame(List.of(new GameSession()))).isNull();
    }

    @Test
    void averageIsNullWhenNothingRecorded() {
        assertThat(DashboardStatsService.calculateAveragePerformance(List.of())).isNull();

        assertThat(
            DashboardStatsService.calculateAveragePerformance(List.of(new GameProgress().sessionsPlayed(0).performance(0.9f)))
        ).isNull();
    }

    @Test
    void averageIsWeightedBySessionsPlayed() {
        // 3 sessions averaging 100% + 1 session at 0% = 75% overall.
        List<GameProgress> progress = List.of(
            new GameProgress().sessionsPlayed(3).performance(1.0f),
            new GameProgress().sessionsPlayed(1).performance(0.0f)
        );

        assertThat(DashboardStatsService.calculateAveragePerformance(progress)).isEqualTo(75);
    }
}
