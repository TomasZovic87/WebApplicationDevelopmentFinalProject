package com.zovic.clublocker.model;

/**
 * Roles for Club Locker.
 *  ADMIN  - full control: add, edit and delete any club, plus the admin console (clubs and users).
 *  FITTER - club fitter / pro shop staff: add clubs and edit ANY club (fix data), but can not delete.
 *  GOLFER - regular member: add clubs, and edit or delete only the clubs they added themselves.
 */
public enum Role {
    ADMIN("Admin"),
    FITTER("Fitter"),
    GOLFER("Golfer");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
