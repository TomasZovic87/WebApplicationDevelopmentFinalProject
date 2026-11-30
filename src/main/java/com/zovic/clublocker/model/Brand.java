package com.zovic.clublocker.model;

/** Defined set of brands a club can belong to. */
public enum Brand {
    CALLAWAY("Callaway"),
    CLEVELAND("Cleveland"),
    COBRA("Cobra"),
    MIZUNO("Mizuno"),
    PING("Ping"),
    SRIXON("Srixon"),
    TAYLORMADE("TaylorMade"),
    TITLEIST("Titleist");

    private final String displayName;

    Brand(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
