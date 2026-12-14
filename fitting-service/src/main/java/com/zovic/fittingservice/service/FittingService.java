package com.zovic.fittingservice.service;

import com.zovic.fittingservice.dto.FittingRequest;
import com.zovic.fittingservice.dto.FittingSummary;
import com.zovic.fittingservice.dto.FittingSummary.ClubTypeStats;
import com.zovic.fittingservice.dto.FittingSummary.TopClub;
import com.zovic.fittingservice.model.ClubType;
import com.zovic.fittingservice.model.FittingSession;
import com.zovic.fittingservice.model.Flex;
import com.zovic.fittingservice.model.Verdict;
import com.zovic.fittingservice.repository.FittingSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;

import static com.zovic.fittingservice.service.FittingCalculator.round;

@Service
public class FittingService {

    private static final int TOP_CLUBS = 5;

    private final FittingSessionRepository repository;
    private final FittingCalculator calculator;

    public FittingService(FittingSessionRepository repository, FittingCalculator calculator) {
        this.repository = repository;
        this.calculator = calculator;
    }

    // ---------- CRUD ----------

    public List<FittingSession> search(Long clubId, ClubType clubType, String golfer) {
        String g = (golfer == null || golfer.isBlank()) ? null : golfer.trim();
        return repository.search(clubId, clubType, g);
    }

    public FittingSession get(Long id) {
        return repository.findById(id).orElseThrow(() -> new FittingNotFoundException(id));
    }

    @Transactional
    public FittingSession create(FittingRequest request) {
        FittingSession session = new FittingSession();
        copy(request, session);
        calculator.apply(session);
        return repository.save(session);
    }

    @Transactional
    public FittingSession update(Long id, FittingRequest request) {
        FittingSession session = get(id);
        copy(request, session);
        calculator.apply(session);     // re-score with the new numbers
        return repository.save(session);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(get(id));
    }

    // ---------- custom: grouped statistics ----------

    public FittingSummary summary(String golfer, ClubType clubType) {
        List<FittingSession> sessions = search(null, clubType, golfer);

        // Averages for each club type, in the enum's order (Driver first)
        Map<ClubType, List<FittingSession>> byType = sessions.stream()
                .collect(Collectors.groupingBy(FittingSession::getClubType,
                        () -> new EnumMap<>(ClubType.class), Collectors.toList()));
        List<ClubTypeStats> typeStats = new ArrayList<>();
        byType.forEach((type, list) -> typeStats.add(new ClubTypeStats(
                type.name(),
                type.getDisplayName(),
                list.size(),
                avg(list, FittingSession::getClubSpeedMph, 1),
                avg(list, FittingSession::getBallSpeedMph, 1),
                avg(list, FittingSession::getSmashFactor, 2),
                avg(list, FittingSession::getCarryYards, 1),
                avg(list, s -> s.getFitScore(), 1),
                (int) Math.round(100.0 * list.stream().filter(s -> s.getLaunchVerdict() == Verdict.OPTIMAL).count() / list.size()),
                mostCommon(list, s -> s.getRecommendedFlex().getDisplayName())
        )));

        // How many sessions ended up at each flex (every flex listed, even at 0)
        Map<String, Long> flexCounts = new LinkedHashMap<>();
        for (Flex f : Flex.values()) {
            flexCounts.put(f.getDisplayName(),
                    sessions.stream().filter(s -> s.getRecommendedFlex() == f).count());
        }

        // Best-fitting clubs: group by club (id if known, else name), rank by average score
        Map<String, List<FittingSession>> byClub = sessions.stream()
                .collect(Collectors.groupingBy(s -> s.getClubId() != null ? "id:" + s.getClubId() : "name:" + s.getClubName()));
        List<TopClub> topClubs = byClub.values().stream()
                .map(list -> {
                    FittingSession first = list.get(0);
                    return new TopClub(first.getClubId(), first.getClubName(), first.getClubType().getDisplayName(),
                            list.size(),
                            avg(list, s -> s.getFitScore(), 1),
                            avg(list, FittingSession::getCarryYards, 1));
                })
                .sorted(Comparator.comparingDouble(TopClub::avgFitScore).reversed()
                        .thenComparing(Comparator.comparingInt(TopClub::sessions).reversed())
                        .thenComparing(TopClub::clubName))
                .limit(TOP_CLUBS)
                .toList();

        int golfers = (int) sessions.stream().map(s -> s.getGolferName().trim().toLowerCase()).distinct().count();

        return new FittingSummary(
                golfer == null || golfer.isBlank() ? null : golfer.trim(),
                clubType == null ? null : clubType.name(),
                sessions.size(),
                golfers,
                avg(sessions, s -> s.getFitScore(), 1),
                typeStats,
                flexCounts,
                topClubs);
    }

    // ---------- helpers ----------

    private static void copy(FittingRequest r, FittingSession s) {
        s.setClubId(r.getClubId());
        s.setClubName(r.getClubName().trim());
        s.setClubType(r.getClubType());
        s.setGolferName(r.getGolferName().trim());
        s.setFitterName(r.getFitterName() == null || r.getFitterName().isBlank() ? null : r.getFitterName().trim());
        s.setClubSpeedMph(r.getClubSpeedMph());
        s.setBallSpeedMph(r.getBallSpeedMph());
        s.setLaunchAngle(r.getLaunchAngle());
        s.setSpinRpm(r.getSpinRpm());
        s.setCarryYards(r.getCarryYards());
        s.setNotes(r.getNotes() == null || r.getNotes().isBlank() ? null : r.getNotes().trim());
    }

    private static double avg(List<FittingSession> list, ToDoubleFunction<FittingSession> f, int places) {
        if (list.isEmpty()) {
            return 0;
        }
        return round(list.stream().mapToDouble(f).average().orElse(0), places);
    }

    private static String mostCommon(List<FittingSession> list, Function<FittingSession, String> f) {
        return list.stream()
                .collect(Collectors.groupingBy(f, LinkedHashMap::new, Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }
}
