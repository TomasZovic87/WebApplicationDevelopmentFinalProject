package com.zovic.fittingservice.dto;

import java.util.List;
import java.util.Map;

/**
 * Response of GET /api/fittings/summary: every matching session grouped and averaged on the server.
 */
public record FittingSummary(
        String golferFilter,
        String clubTypeFilter,
        int totalSessions,
        int distinctGolfers,
        double averageFitScore,
        List<ClubTypeStats> byClubType,
        Map<String, Long> flexDistribution,
        List<TopClub> topClubs
) {

    /** Averages for one club type. */
    public record ClubTypeStats(
            String clubType,
            String clubTypeName,
            int sessions,
            double avgClubSpeed,
            double avgBallSpeed,
            double avgSmash,
            double avgCarry,
            double avgFitScore,
            int optimalLaunchPercent,
            String mostCommonFlex
    ) {}

    /** A club ranked by its average fit score across sessions. */
    public record TopClub(
            Long clubId,
            String clubName,
            String clubTypeName,
            int sessions,
            double avgFitScore,
            double avgCarry
    ) {}
}
