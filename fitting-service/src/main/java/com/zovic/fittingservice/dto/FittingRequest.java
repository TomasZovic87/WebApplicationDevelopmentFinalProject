package com.zovic.fittingservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.zovic.fittingservice.model.ClubType;
import jakarta.validation.constraints.*;

/**
 * JSON body for POST and PUT /api/fittings.
 * Only the numbers a launch monitor gives; the service works out everything else,
 * so a client can never send its own fit score or flex.
 */
public class FittingRequest {

    @Positive(message = "clubId must be a positive number.")
    private Long clubId;

    @NotBlank(message = "Club name is required.")
    @Size(max = 80, message = "Club name must be 80 characters or fewer.")
    private String clubName;

    @NotNull(message = "Club type is required (DRIVER, FAIRWAY_WOOD, HYBRID, IRONS or WEDGE).")
    private ClubType clubType;

    @NotBlank(message = "Golfer name is required.")
    @Size(max = 40, message = "Golfer name must be 40 characters or fewer.")
    private String golferName;

    @Size(max = 30, message = "Fitter name must be 30 characters or fewer.")
    private String fitterName;

    @NotNull(message = "Club speed is required.")
    @DecimalMin(value = "40", message = "Club speed must be between 40 and 150 mph.")
    @DecimalMax(value = "150", message = "Club speed must be between 40 and 150 mph.")
    private Double clubSpeedMph;

    @NotNull(message = "Ball speed is required.")
    @DecimalMin(value = "40", message = "Ball speed must be between 40 and 220 mph.")
    @DecimalMax(value = "220", message = "Ball speed must be between 40 and 220 mph.")
    private Double ballSpeedMph;

    @NotNull(message = "Launch angle is required.")
    @DecimalMin(value = "-5", message = "Launch angle must be between -5 and 45 degrees.")
    @DecimalMax(value = "45", message = "Launch angle must be between -5 and 45 degrees.")
    private Double launchAngle;

    @NotNull(message = "Spin is required.")
    @Min(value = 500, message = "Spin must be between 500 and 12,000 rpm.")
    @Max(value = 12000, message = "Spin must be between 500 and 12,000 rpm.")
    private Integer spinRpm;

    @NotNull(message = "Carry distance is required.")
    @DecimalMin(value = "10", message = "Carry must be between 10 and 400 yards.")
    @DecimalMax(value = "400", message = "Carry must be between 10 and 400 yards.")
    private Double carryYards;

    @Size(max = 300, message = "Notes must be 300 characters or fewer.")
    private String notes;

    /**
     * Cross-field check: ball speed divided by club speed (smash factor) can not physically
     * be much above 1.5. Anything outside 0.9 - 1.6 is a typo, so it is rejected.
     * Reported against the ballSpeedMph field.
     */
    @JsonIgnore
    @AssertTrue(message = "Ball speed must be between 0.9x and 1.6x club speed. Check both numbers.")
    public boolean isBallSpeedRealistic() {
        if (clubSpeedMph == null || ballSpeedMph == null || clubSpeedMph <= 0) {
            return true;   // the @NotNull rules report missing values
        }
        double smash = ballSpeedMph / clubSpeedMph;
        return smash >= 0.9 && smash <= 1.6;
    }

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
}
