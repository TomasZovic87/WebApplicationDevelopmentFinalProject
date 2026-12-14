package com.zovic.clublocker.controller;

import com.zovic.clublocker.fitting.FittingClient;
import com.zovic.clublocker.fitting.FittingDtos.FittingRequest;
import com.zovic.clublocker.fitting.FittingDtos.FittingSession;
import com.zovic.clublocker.fitting.FittingDtos.FittingSummary;
import com.zovic.clublocker.fitting.FittingForm;
import com.zovic.clublocker.fitting.ServiceResult;
import com.zovic.clublocker.model.ClubType;
import com.zovic.clublocker.model.GolfClub;
import com.zovic.clublocker.model.User;
import com.zovic.clublocker.repository.GolfClubRepository;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Club Locker pages that use the Fitting Service (port 8081) through FittingClient / RestTemplate.
 *
 *   GET  /fittings                    dashboard with live data from the service (any logged-in user)
 *   GET  /clubs/{id}/fittings/new     "Log a fitting" form (FITTER, ADMIN)
 *   POST /clubs/{id}/fittings         sends the session to the service with a POST (FITTER, ADMIN)
 *   POST /fittings/{id}/delete        deletes a session on the service (ADMIN)
 */
@Controller
public class FittingController {

    private static final int RECENT_LIMIT = 15;
    private static final Set<String> FORM_FIELDS = Set.of(
            "golferName", "clubSpeedMph", "ballSpeedMph", "launchAngle", "spinRpm", "carryYards", "notes");

    private final FittingClient client;
    private final GolfClubRepository clubs;

    public FittingController(FittingClient client, GolfClubRepository clubs) {
        this.client = client;
        this.clubs = clubs;
    }

    @InitBinder("fitting")
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
        binder.setAllowedFields(FORM_FIELDS.toArray(new String[0]));
    }

    // ---------- dashboard ----------

    @GetMapping("/fittings")
    public String dashboard(@RequestParam(required = false) String golfer,
                            @RequestParam(required = false) ClubType clubType,
                            Model model) {
        if (clubType == ClubType.PUTTER) {
            clubType = null;   // putters are not fitted from launch data
        }
        String type = clubType == null ? null : clubType.name();
        String golferFilter = golfer == null || golfer.isBlank() ? null : golfer.trim();

        ServiceResult<FittingSummary> summary = client.summary(golferFilter, type);
        // only call again if the first call reached the service
        ServiceResult<List<FittingSession>> recent = summary.isOffline()
                ? ServiceResult.offline(summary.error())
                : client.search(golferFilter, type, null, RECENT_LIMIT);

        model.addAttribute("summary", summary);
        model.addAttribute("recent", recent);
        model.addAttribute("serviceUrl", client.getBaseUrl());
        model.addAttribute("golfer", golferFilter);
        model.addAttribute("clubType", clubType);
        model.addAttribute("fittableTypes", fittableTypes());
        return "fittings/dashboard";
    }

    // ---------- log a fitting (sends a POST to the service) ----------

    @GetMapping("/clubs/{id}/fittings/new")
    @PreAuthorize("hasAnyRole('FITTER', 'ADMIN')")
    public String newFitting(@PathVariable Long id, Model model) {
        GolfClub club = fittableClub(id);
        model.addAttribute("club", club);
        model.addAttribute("fitting", new FittingForm());
        model.addAttribute("serviceUrl", client.getBaseUrl());
        return "fittings/form";
    }

    @PostMapping("/clubs/{id}/fittings")
    @PreAuthorize("hasAnyRole('FITTER', 'ADMIN')")
    public String createFitting(@PathVariable Long id,
                                @Valid @ModelAttribute("fitting") FittingForm form,
                                BindingResult result,
                                @AuthenticationPrincipal User fitter,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        GolfClub club = fittableClub(id);
        model.addAttribute("club", club);
        model.addAttribute("serviceUrl", client.getBaseUrl());

        if (!result.hasFieldErrors("clubSpeedMph") && !result.hasFieldErrors("ballSpeedMph")
                && !form.hasRealisticSmash()) {
            result.rejectValue("ballSpeedMph", "smash",
                    "Ball speed must be between 0.9x and 1.6x club speed. Check both numbers.");
        }
        if (result.hasErrors()) {
            return "fittings/form";
        }

        FittingRequest request = new FittingRequest(
                club.getId(),
                club.getBrand().getDisplayName() + " " + club.getModel(),
                club.getClubType().name(),
                form.getGolferName(),
                fitter.getUsername(),
                form.getClubSpeedMph(),
                form.getBallSpeedMph(),
                form.getLaunchAngle(),
                form.getSpinRpm(),
                form.getCarryYards(),
                form.getNotes());

        ServiceResult<FittingSession> saved = client.create(request);

        if (saved.isOffline()) {
            // Keep everything the user typed and explain; nothing is lost and nothing crashes
            model.addAttribute("serviceDown", true);
            model.addAttribute("serviceError", saved.error());
            return "fittings/form";
        }
        if (!saved.isOk()) {
            // The service rejected it: show its messages against our own fields
            for (Map.Entry<String, String> e : saved.fieldErrors().entrySet()) {
                if (FORM_FIELDS.contains(e.getKey())) {
                    result.rejectValue(e.getKey(), "service", e.getValue());
                }
            }
            model.addAttribute("serviceError", saved.error());
            return "fittings/form";
        }

        FittingSession s = saved.data();
        redirectAttributes.addFlashAttribute("message",
                "Fitting saved for " + s.golferName() + ": fit score " + s.fitScore()
                        + "/100, recommended flex " + s.recommendedFlexName() + ".");
        return "redirect:/clubs/" + id + "#fittings";
    }

    // ---------- delete (ADMIN) ----------

    @PostMapping("/fittings/{fittingId}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String deleteFitting(@PathVariable Long fittingId, RedirectAttributes redirectAttributes) {
        ServiceResult<Boolean> deleted = client.delete(fittingId);
        if (deleted.isOk()) {
            redirectAttributes.addFlashAttribute("message", "Fitting session #" + fittingId + " was deleted.");
        } else {
            redirectAttributes.addFlashAttribute("error", deleted.error());
        }
        return "redirect:/fittings";
    }

    // ---------- helpers ----------

    private GolfClub fittableClub(Long id) {
        GolfClub club = clubs.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club not found"));
        if (club.getClubType() == ClubType.PUTTER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Putters are fitted by length, lie and stroke, not launch-monitor data.");
        }
        return club;
    }

    private static List<ClubType> fittableTypes() {
        return Arrays.stream(ClubType.values()).filter(t -> t != ClubType.PUTTER).toList();
    }
}
