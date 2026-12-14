package com.zovic.fittingservice.dto;

import com.zovic.fittingservice.model.Flex;
import com.zovic.fittingservice.model.Verdict;

/**
 * What the calculator works out from one set of launch-monitor numbers.
 * Returned on its own by GET /api/fittings/recommend, and copied onto every saved session.
 */
public record Recommendation(
        String clubType,
        double smashFactor,
        double targetSmash,
        double driverEquivalentSpeed,
        Flex recommendedFlex,
        String recommendedFlexName,
        Verdict launchVerdict,
        String idealLaunch,
        Verdict spinVerdict,
        String idealSpin,
        int fitScore,
        String advice
) {}
