package com.zovic.fittingservice.model;

/** Shaft flex, chosen from driver-equivalent club speed (mph). */
public enum Flex {
    LADIES("Ladies (L)", 0),
    SENIOR("Senior (A)", 72),
    REGULAR("Regular (R)", 85),
    STIFF("Stiff (S)", 97),
    X_STIFF("Extra Stiff (X)", 110);

    private final String displayName;
    /** Lowest driver-equivalent speed for this flex. */
    private final double minDriverSpeed;

    Flex(String displayName, double minDriverSpeed) {
        this.displayName = displayName;
        this.minDriverSpeed = minDriverSpeed;
    }

    public String getDisplayName() { return displayName; }

    public static Flex forDriverSpeed(double mph) {
        Flex result = LADIES;
        for (Flex f : values()) {
            if (mph >= f.minDriverSpeed) {
                result = f;
            }
        }
        return result;
    }
}
