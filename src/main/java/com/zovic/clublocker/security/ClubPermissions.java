package com.zovic.clublocker.security;

import com.zovic.clublocker.model.GolfClub;
import com.zovic.clublocker.model.Role;
import com.zovic.clublocker.model.User;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Central place for "who may do what to which club".
 * Used by the controllers (to enforce) and by templates via ${@perm.canEdit(...)} (to show or hide buttons).
 *
 *  ADMIN  : edit + delete any club
 *  FITTER : edit any club, can NOT delete
 *  GOLFER : edit + delete only clubs they added
 */
@Component("perm")
public class ClubPermissions {

    public boolean canEdit(Authentication auth, GolfClub club) {
        User user = currentUser(auth);
        if (user == null) {
            return false;
        }
        return user.getRole() == Role.ADMIN
                || user.getRole() == Role.FITTER
                || isOwner(user, club);
    }

    public boolean canDelete(Authentication auth, GolfClub club) {
        User user = currentUser(auth);
        if (user == null) {
            return false;
        }
        return user.getRole() == Role.ADMIN
                || (user.getRole() == Role.GOLFER && isOwner(user, club));
    }

    private User currentUser(Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof User user) {
            return user;
        }
        return null;   // anonymous
    }

    private boolean isOwner(User user, GolfClub club) {
        return club.getCreatedBy() != null
                && club.getCreatedBy().getId().equals(user.getId());
    }
}
