package com.zovic.clublocker.fitting;

import jakarta.validation.constraints.*;

/**
 * The "Log a fitting" form. Checked here first (same rules as the service),
 * so the user gets messages without a round trip; the service checks again.
 * Club, club type and fitter are not on the form: they come from the club record and the login.
 */
public class FittingForm {

    @NotBlank(message = "Golfer name is required.")
    @Size(max = 40, message = "Golfer name must be 40 characters or fewer.")
    private String golferName;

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

    /** Smash factor (ball speed / club speed) outside 0.9 - 1.6 means one of the numbers is a typo. */
    public boolean hasRealisticSmash() {
        if (clubSpeedMph == null || ballSpeedMph == null || clubSpeedMph <= 0) {
            return true;
        }
        double smash = ballSpeedMph / clubSpeedMph;
        return smash >= 0.9 && smash <= 1.6;
    }

    public String getGolferName() { return golferName; }
    public void setGolferName(String golferName) { this.golferName = golferName; }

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
