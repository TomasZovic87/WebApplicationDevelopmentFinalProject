package com.zovic.fittingservice.service;

import com.zovic.fittingservice.dto.Recommendation;
import com.zovic.fittingservice.model.ClubType;
import com.zovic.fittingservice.model.FittingSession;
import com.zovic.fittingservice.model.Flex;
import com.zovic.fittingservice.model.Verdict;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The service's domain logic: turns launch-monitor numbers into a fitting result.
 *
 *  - Smash factor   = ball speed / club speed (quality of strike).
 *  - Flex           = from the driver-equivalent club speed (a 7-iron swung at 80 mph is
 *                     about a 96 mph driver swing), using the thresholds in Flex.
 *  - Launch / spin  = LOW, OPTIMAL or HIGH against the window for that club type.
 *  - Fit score 0-100: starts at 100 and loses points for launch and spin outside the
 *                     window and for a smash factor below the target.
 *  - Advice         = plain-English next steps built from the above.
 */
@Component
public class FittingCalculator {

    public Recommendation evaluate(ClubType type, double clubSpeed, double ballSpeed,
                                   double launch, int spin) {
        double smash = clubSpeed > 0 ? ballSpeed / clubSpeed : 0;
        double driverSpeed = clubSpeed * type.getDriverSpeedFactor();
        Flex flex = Flex.forDriverSpeed(driverSpeed);

        Verdict launchVerdict = verdict(launch, type.getLaunchMin(), type.getLaunchMax());
        Verdict spinVerdict = verdict(spin, type.getSpinMin(), type.getSpinMax());

        // ---- score ----
        double launchOff = distanceOutside(launch, type.getLaunchMin(), type.getLaunchMax());
        double spinOff = distanceOutside(spin, type.getSpinMin(), type.getSpinMax());
        double smashShort = Math.max(0, type.getTargetSmash() - smash);

        double score = 100
                - Math.min(35, launchOff * 6)            // 6 points per degree outside the window
                - Math.min(35, spinOff / 100.0 * 3)      // 3 points per 100 rpm outside
                - Math.min(40, smashShort * 400);        // 4 points per 0.01 of smash below target
        int fitScore = (int) Math.round(Math.max(0, Math.min(100, score)));

        // ---- advice ----
        String name = type == ClubType.IRONS ? "irons" : "a " + type.getDisplayName().toLowerCase();
        List<String> tips = new ArrayList<>();
        if (launchVerdict == Verdict.LOW) {
            tips.add(String.format("Launch is low for %s (%.1f°, ideal %s): add loft or try a higher-launching shaft.",
                    name, launch, launchWindow(type)));
        } else if (launchVerdict == Verdict.HIGH) {
            tips.add(String.format("Launch is high for %s (%.1f°, ideal %s): take off loft or try a lower-launching shaft.",
                    name, launch, launchWindow(type)));
        }
        if (spinVerdict == Verdict.LOW) {
            tips.add(String.format("Spin is low (%,d rpm, ideal %s): the ball may drop out of the air, so add loft or a higher-spin head.",
                    spin, spinWindow(type)));
        } else if (spinVerdict == Verdict.HIGH) {
            tips.add(String.format("Spin is high (%,d rpm, ideal %s): a lower-spin head or a heavier, stiffer shaft would help.",
                    spin, spinWindow(type)));
        }
        if (smashShort > 0.005) {
            tips.add(String.format("Smash factor %.2f is below the %.2f target: work on centred contact and check length, lie and grip size.",
                    smash, type.getTargetSmash()));
        }
        if (tips.isEmpty()) {
            tips.add("Launch, spin and strike are all in the window: this setup fits.");
        }
        tips.add(String.format("Recommended flex: %s (driver-equivalent speed %.0f mph).",
                flex.getDisplayName(), driverSpeed));

        return new Recommendation(
                type.getDisplayName(),
                round(smash, 2),
                type.getTargetSmash(),
                round(driverSpeed, 1),
                flex,
                flex.getDisplayName(),
                launchVerdict,
                launchWindow(type),
                spinVerdict,
                spinWindow(type),
                fitScore,
                String.join(" ", tips));
    }

    /** Works out the computed fields of a session from its input numbers. */
    public void apply(FittingSession s) {
        Recommendation r = evaluate(s.getClubType(), s.getClubSpeedMph(), s.getBallSpeedMph(),
                s.getLaunchAngle(), s.getSpinRpm());
        s.setSmashFactor(r.smashFactor());
        s.setRecommendedFlex(r.recommendedFlex());
        s.setLaunchVerdict(r.launchVerdict());
        s.setSpinVerdict(r.spinVerdict());
        s.setFitScore(r.fitScore());
        s.setAdvice(r.advice());
    }

    // ---------- helpers ----------

    private static Verdict verdict(double value, double min, double max) {
        if (value < min) return Verdict.LOW;
        if (value > max) return Verdict.HIGH;
        return Verdict.OPTIMAL;
    }

    private static double distanceOutside(double value, double min, double max) {
        if (value < min) return min - value;
        if (value > max) return value - max;
        return 0;
    }

    private static String launchWindow(ClubType t) {
        return String.format("%.0f-%.0f°", t.getLaunchMin(), t.getLaunchMax());
    }

    private static String spinWindow(ClubType t) {
        return String.format("%,d-%,d rpm", t.getSpinMin(), t.getSpinMax());
    }

    static double round(double value, int places) {
        double f = Math.pow(10, places);
        return Math.round(value * f) / f;
    }
}
