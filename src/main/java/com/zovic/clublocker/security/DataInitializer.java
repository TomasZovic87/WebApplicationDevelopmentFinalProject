package com.zovic.clublocker.security;

import com.zovic.clublocker.model.*;
import com.zovic.clublocker.repository.GolfClubRepository;
import com.zovic.clublocker.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Creates demo accounts at startup. Passwords are encoded with BCrypt here,
 * so no plain-text or pre-computed hash needs to live in data.sql.
 *
 *   admin  / Admin123!   (ADMIN)
 *   fitter / Fitter123!  (FITTER)
 *   golfer / Golfer123!  (GOLFER)
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository users;
    private final GolfClubRepository clubs;
    private final PasswordEncoder encoder;

    public DataInitializer(UserRepository users, GolfClubRepository clubs, PasswordEncoder encoder) {
        this.users = users;
        this.clubs = clubs;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        createUser("admin", "admin@clublocker.local", "Admin123!", Role.ADMIN);
        createUser("fitter", "fitter@clublocker.local", "Fitter123!", Role.FITTER);
        User golfer = createUser("golfer", "golfer@clublocker.local", "Golfer123!", Role.GOLFER);

        // One club owned by the demo golfer so the "edit/delete only your own" rule can be shown
        if (golfer != null) {
            GolfClub club = new GolfClub();
            club.setBrand(Brand.TITLEIST);
            club.setModel("TSR2");
            club.setClubType(ClubType.DRIVER);
            club.setReleaseYear(2022);
            club.setLoft(10.0);
            club.setPrice(new BigDecimal("599.99"));
            club.setNotes("Added by the demo golfer account.");
            club.setCreatedBy(golfer);
            clubs.save(club);
        }
    }

    private User createUser(String username, String email, String rawPassword, Role role) {
        if (users.existsByUsernameIgnoreCase(username)) {
            return null;
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(encoder.encode(rawPassword));
        user.setRole(role);
        return users.save(user);
    }
}
