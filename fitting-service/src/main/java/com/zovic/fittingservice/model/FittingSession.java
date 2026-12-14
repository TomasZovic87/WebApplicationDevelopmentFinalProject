package com.zovic.fittingservice.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * One fitting session: the launch-monitor numbers a golfer hit with one club,
 * plus the results the service worked out from them (smash factor, flex, verdicts, score, advice).
 * The computed fields are never taken from the client; FittingCalculator sets them.
 */
@Entity
@Table(name = "fitting_session")
public class FittingSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ---------- which club (an id in Club Locker, plus a copy of its name) ----------

    /** Id of the club in Club Locker. Optional, so the service can also be used on its own. */
    @Column(name = "club_id")
    private Long clubId;

    @Column(name = "club_name", nullable = false, length = 80)
    private String clubName;

    @Enumerated(EnumType.STRING)
    @Column(name = "club_type", nullable = false)
    private ClubType clubType;

    // ---------- who ----------

    @Column(name = "golfer_name", nullable = false, length = 40)
    private String golferName;

    @Column(name = "fitter_name", length = 30)
    private String fitterName;

    // ---------- launch monitor input ----------

    @Column(name = "club_speed", nullable = false)
    private Double clubSpeedMph;

    @Column(name = "ball_speed", nullable = false)
    private Double ballSpeedMph;

    @Column(name = "launch_angle", nullable = false)
    private Double launchAngle;

    @Column(name = "spin_rpm", nullable = false)
    private Integer spinRpm;

    @Column(name = "carry_yards", nullable = false)
    private Double carryYards;

    @Column(length = 300)
    private String notes;

    // ---------- computed by FittingCalculator ----------

    @Column(name = "smash_factor", nullable = false)
    private Double smashFactor;

    @Enumerated(EnumType.STRING)
    @Column(name = "recommended_flex", nullable = false)
    private Flex recommendedFlex;

    @Enumerated(EnumType.STRING)
    @Column(name = "launch_verdict", nullable = false)
    private Verdict launchVerdict;

    @Enumerated(EnumType.STRING)
    @Column(name = "spin_verdict", nullable = false)
    private Verdict spinVerdict;

    @Column(name = "fit_score", nullable = false)
    private Integer fitScore;

    @Column(nullable = false, length = 500)
    private String advice;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    /** Display names for the JSON, so clients do not need their own copy of the enums. */
    public String getClubTypeName() { return clubType == null ? null : clubType.getDisplayName(); }
    public String getRecommendedFlexName() { return recommendedFlex == null ? null : recommendedFlex.getDisplayName(); }

    // ---------- getters / setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getClubId() { return clubId; }
    public void setClubId(Long clubId) { this.clubId = clubId; }

    public String getClubName() { return clubName; }
    public void setClubName(String clubName) { this.clubName = clubName; }

    public ClubType getClubType() { return clubType; }
    public void setClubType(ClubType clubType) { this.clubType = clubType; }

    public String getGolferName() { return golferName; }
    public void setGolferName(String golferName) { this.golferName = golferName; }

    public String getFitterName() { return fitterName; }
    public void setFitterName(String fitterName) { this.fitterName = fitterName; }

    public Double getClubSpeedMph() { return clubSpeedMph; }
    public void setClubSpeedMph(Double clubSpeedMph) { this.clubSpeedMph = clubSpeedMph; }

    public Double getBallSpeedMph() { return ballSpeedMph; }
    public void setBallSpeedMph(Double ballSpeedMph) { this.ballSpeedMph = ballSpeedMph; }

    public Double getLaunchAngle() { return launchAngle; }
    public void setLaunchAngle(Double launchAngle) { this.launchAngle = launchAngle; }

    public Integer getSpinRpm() { return spinRpm; }
    public void setSpinRpm(Integer spinRpm) { this.spinRpm = spinRpm; }

    public Double getCarryYards() { return carryYards; }
    public void setCarryYards(Double carryYards) { this.carryYards = carryYards; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Double getSmashFactor() { return smashFactor; }
    public void setSmashFactor(Double smashFactor) { this.smashFactor = smashFactor; }

    public Flex getRecommendedFlex() { return recommendedFlex; }
    public void setRecommendedFlex(Flex recommendedFlex) { this.recommendedFlex = recommendedFlex; }

    public Verdict getLaunchVerdict() { return launchVerdict; }
    public void setLaunchVerdict(Verdict launchVerdict) { this.launchVerdict = launchVerdict; }

    public Verdict getSpinVerdict() { return spinVerdict; }
    public void setSpinVerdict(Verdict spinVerdict) { this.spinVerdict = spinVerdict; }

    public Integer getFitScore() { return fitScore; }
    public void setFitScore(Integer fitScore) { this.fitScore = fitScore; }

    public String getAdvice() { return advice; }
    public void setAdvice(String advice) { this.advice = advice; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
