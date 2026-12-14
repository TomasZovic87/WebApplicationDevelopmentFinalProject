package com.zovic.clublocker.fitting;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * JSON shapes exchanged with the Fitting Service (port 8081).
 * Unknown fields are ignored, so the service can add fields without breaking Club Locker.
 */
public final class FittingDtos {

    private FittingDtos() {}

    /** Body Club Locker POSTs to /api/fittings. */
    public record FittingRequest(
            Long clubId,
            String clubName,
            String clubType,
            String golferName,
            String fitterName,
            Double clubSpeedMph,
            Double ballSpeedMph,
            Double launchAngle,
            Integer spinRpm,
            Double carryYards,
            String notes
    ) {}

    /** One stored session, including what the service worked out. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FittingSession(
            Long id,
            Long clubId,
            String clubName,
            String clubType,
            String clubTypeName,
            String golferName,
            String fitterName,
            Double clubSpeedMph,
            Double ballSpeedMph,
            Double launchAngle,
            Integer spinRpm,
            Double carryYards,
            String notes,
            Double smashFactor,
            String recommendedFlex,
            String recommendedFlexName,
            String launchVerdict,
            String spinVerdict,
            Integer fitScore,
            String advice,
            LocalDateTime createdAt
    ) {}

    /** Response of GET /api/fittings/summary. */
    @JsonIgnoreProperties(ignoreUnknown = true)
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
        /** Largest flex count, used to scale the bars on the dashboard. */
        public long maxFlexCount() {
            return flexDistribution == null ? 0
                    : flexDistribution.values().stream().mapToLong(Long::longValue).max().orElse(0);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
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

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TopClub(
            Long clubId,
            String clubName,
            String clubTypeName,
            int sessions,
            double avgFitScore,
            double avgCarry
    ) {}

    /** Error body the service returns for 400 and 404. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ApiError(int status, String error, String message, Map<String, String> fieldErrors) {}
}
