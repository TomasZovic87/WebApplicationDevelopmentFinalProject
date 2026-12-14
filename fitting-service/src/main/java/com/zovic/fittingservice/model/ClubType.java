package com.zovic.fittingservice.model;

/**
 * Club types that can be fitted from launch-monitor numbers.
 * Same names as Club Locker's ClubType so the two apps can share values over JSON.
 * Putters are left out on purpose: they are fitted by length, lie and stroke, not launch data.
 *
 * Each type knows its ideal launch and spin window, the smash factor a good strike
 * should reach, and how to convert its club speed to a driver-equivalent speed
 * (used to choose a shaft flex).
 */
public enum ClubType {
    //            display          launchMin launchMax spinMin spinMax  smash  driverSpeedFactor
    DRIVER      ("Driver",          11.0,     15.0,     1900,   2700,  1.45,  1.00),
    FAIRWAY_WOOD("Fairway Wood",    10.0,     14.0,     3000,   4200,  1.43,  1.07),
    HYBRID      ("Hybrid",          11.0,     15.0,     3800,   5000,  1.40,  1.12),
    IRONS       ("Irons",           15.0,     20.0,     6000,   7500,  1.33,  1.20),
    WEDGE       ("Wedge",           24.0,     32.0,     8500,  11000,  1.20,  1.30);

    private final String displayName;
    private final double launchMin;
    private final double launchMax;
    private final int spinMin;
    private final int spinMax;
    private final double targetSmash;
    private final double driverSpeedFactor;

    ClubType(String displayName, double launchMin, double launchMax, int spinMin, int spinMax,
             double targetSmash, double driverSpeedFactor) {
        this.displayName = displayName;
        this.launchMin = launchMin;
        this.launchMax = launchMax;
        this.spinMin = spinMin;
        this.spinMax = spinMax;
        this.targetSmash = targetSmash;
        this.driverSpeedFactor = driverSpeedFactor;
    }

    public String getDisplayName() { return displayName; }
    public double getLaunchMin() { return launchMin; }
    public double getLaunchMax() { return launchMax; }
    public int getSpinMin() { return spinMin; }
    public int getSpinMax() { return spinMax; }
    public double getTargetSmash() { return targetSmash; }
    public double getDriverSpeedFactor() { return driverSpeedFactor; }
}
