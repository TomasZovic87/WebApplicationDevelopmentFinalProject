package com.zovic.fittingservice.controller;

import com.zovic.fittingservice.dto.FittingSummary;
import com.zovic.fittingservice.dto.Recommendation;
import com.zovic.fittingservice.model.ClubType;
import com.zovic.fittingservice.service.FittingCalculator;
import com.zovic.fittingservice.service.FittingService;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Custom endpoints that do server-side calculation (not plain CRUD).
 *
 *   GET /api/fittings/summary   [?golfer= &clubType=]
 *       Groups every matching session by club type (averages, % optimal launch, most common flex),
 *       counts sessions per flex, and ranks the five best-fitting clubs.
 *
 *   GET /api/fittings/recommend ?clubType= &clubSpeed= &ballSpeed= &launch= &spin=
 *       Runs the fitting calculator on one set of numbers without saving anything.
 *       The range annotations are checked by Spring MVC's built-in method validation (400 if out of range).
 */
@RestController
@RequestMapping("/api/fittings")
public class FittingInsightsController {

    private final FittingService service;
    private final FittingCalculator calculator;

    public FittingInsightsController(FittingService service, FittingCalculator calculator) {
        this.service = service;
        this.calculator = calculator;
    }

    @GetMapping("/summary")
    public FittingSummary summary(@RequestParam(required = false) String golfer,
                                  @RequestParam(required = false) ClubType clubType) {
        return service.summary(golfer, clubType);
    }

    @GetMapping("/recommend")
    public Recommendation recommend(
            @RequestParam ClubType clubType,
            @RequestParam @DecimalMin("40") @DecimalMax("150") double clubSpeed,
            @RequestParam @DecimalMin("40") @DecimalMax("220") double ballSpeed,
            @RequestParam @DecimalMin("-5") @DecimalMax("45") double launch,
            @RequestParam @Min(500) @Max(12000) int spin) {
        return calculator.evaluate(clubType, clubSpeed, ballSpeed, launch, spin);
    }
}
