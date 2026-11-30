package com.zovic.clublocker.model;

/** Defined set of club categories. */
public enum ClubType {
    DRIVER("Driver"),
    FAIRWAY_WOOD("Fairway Wood"),
    HYBRID("Hybrid"),
    IRONS("Irons"),
    WEDGE("Wedge"),
    PUTTER("Putter");

    private final String displayName;

    ClubType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
