package com.zovic.fittingservice;

import com.zovic.fittingservice.model.ClubType;
import com.zovic.fittingservice.model.FittingSession;
import com.zovic.fittingservice.repository.FittingSessionRepository;
import com.zovic.fittingservice.service.FittingCalculator;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

import static com.zovic.fittingservice.model.ClubType.*;

/**
 * Seeds sample fitting sessions on startup. Every session goes through the FittingCalculator,
 * so the stored fit scores, flex and advice are real results, not typed-in values.
 *
 * The clubId values match the clubs Club Locker seeds from its data.sql (1-20), plus
 * 21 = the Titleist TSR2 owned by the demo golfer account, so the club pages in
 * Club Locker show these sessions.
 */
@Component
public class DataLoader implements CommandLineRunner {

    private final FittingSessionRepository repository;
    private final FittingCalculator calculator;

    public DataLoader(FittingSessionRepository repository, FittingCalculator calculator) {
        this.repository = repository;
        this.calculator = calculator;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        //   clubId  club name                         type          golfer    fitter    club  ball   launch spin  carry  days ago
        add(1L,  "Callaway Rogue ST Max",           DRIVER,       "Tomas",  "fitter", 104, 152.0, 13.2, 2450, 262, 20);
        add(3L,  "TaylorMade Qi10",                 DRIVER,       "Tomas",  "fitter", 105, 154.0, 11.0, 2950, 258, 19);
        add(7L,  "Ping G430 Max",                   DRIVER,       "Dana",   "fitter",  88, 127.0, 14.5, 2600, 208, 18);
        add(6L,  "Titleist TSR3",                   DRIVER,       "Marcus", "fitter", 112, 166.0, 10.2, 2150, 285, 16);
        add(2L,  "Callaway Paradym",                DRIVER,       "Priya",  "fitter",  79, 112.0, 16.5, 3100, 178, 15);
        add(9L,  "Callaway Rogue ST Max",           FAIRWAY_WOOD, "Tomas",  "fitter",  98, 141.0, 13.0, 4300, 225, 13);
        add(10L, "TaylorMade Stealth 2",            FAIRWAY_WOOD, "Marcus", "fitter", 106, 152.0, 11.5, 3400, 248, 12);
        add(11L, "Ping G430",                       HYBRID,       "Dana",   "fitter",  82, 113.0, 12.5, 4600, 172, 10);
        add(12L, "Cobra Aerojet",                   HYBRID,       "Tomas",  "fitter",  92, 128.0, 13.8, 4400, 205,  9);
        add(13L, "Srixon ZXi5",                     IRONS,        "Tomas",  "fitter",  86, 116.0, 17.2, 6400, 172,  7);
        add(14L, "Titleist T100",                   IRONS,        "Marcus", "fitter",  90, 121.0, 16.0, 6900, 176,  6);
        add(15L, "Mizuno JPX923 Hot Metal",         IRONS,        "Priya",  "fitter",  68,  89.0, 21.5, 6100, 128,  5);
        add(16L, "Cleveland RTX 6 ZipCore",         WEDGE,        "Tomas",  "fitter",  74,  88.0, 27.5, 9600, 105,  3);
        add(17L, "Titleist Vokey SM10",             WEDGE,        "Dana",   "fitter",  66,  77.0, 33.5, 8900,  82,  2);
        add(21L, "Titleist TSR2",                   DRIVER,       "golfer", null,      95, 139.0, 12.4, 2550, 236,  1);
    }

    private void add(Long clubId, String clubName, ClubType type, String golfer, String fitter,
                     double clubSpeed, double ballSpeed, double launch, int spin, double carry, int daysAgo) {
        FittingSession s = new FittingSession();
        s.setClubId(clubId);
        s.setClubName(clubName);
        s.setClubType(type);
        s.setGolferName(golfer);
        s.setFitterName(fitter);
        s.setClubSpeedMph(clubSpeed);
        s.setBallSpeedMph(ballSpeed);
        s.setLaunchAngle(launch);
        s.setSpinRpm(spin);
        s.setCarryYards(carry);
        s.setCreatedAt(LocalDateTime.now().minusDays(daysAgo));
        calculator.apply(s);
        repository.save(s);
    }
}
