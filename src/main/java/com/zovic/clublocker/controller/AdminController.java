package com.zovic.clublocker.controller;

import com.zovic.clublocker.fitting.FittingClient;
import com.zovic.clublocker.model.*;
import com.zovic.clublocker.repository.GolfClubRepository;
import com.zovic.clublocker.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Admin console. Protected twice: by the SecurityFilterChain (/admin/** needs ROLE_ADMIN)
 * and by @PreAuthorize on the class.
 */
@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private static final int PAGE_SIZE = 10;

    private final GolfClubRepository clubRepository;
    private final UserRepository userRepository;
    private final SessionRegistry sessionRegistry;
    private final FittingClient fittingClient;

    public AdminController(GolfClubRepository clubRepository,
                           UserRepository userRepository,
                           SessionRegistry sessionRegistry,
                           FittingClient fittingClient) {
        this.clubRepository = clubRepository;
        this.userRepository = userRepository;
        this.sessionRegistry = sessionRegistry;
        this.fittingClient = fittingClient;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
        binder.setAllowedFields("brand", "model", "clubType", "releaseYear", "loft", "price", "notes");
    }

    // ---------- Dashboard ----------

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("clubCount", clubRepository.count());
        model.addAttribute("userCount", userRepository.count());
        model.addAttribute("adminCount", userRepository.countByRole(Role.ADMIN));
        model.addAttribute("fitterCount", userRepository.countByRole(Role.FITTER));
        model.addAttribute("golferCount", userRepository.countByRole(Role.GOLFER));
        // Live status of the Fitting Service (the dashboard still loads if it is down)
        model.addAttribute("fittingSummary", fittingClient.summary(null, null));
        model.addAttribute("serviceUrl", fittingClient.getBaseUrl());
        return "admin/dashboard";
    }

    // ---------- Manage clubs ----------

    @GetMapping("/clubs")
    public String clubs(@RequestParam(defaultValue = "0") int page, Model model) {
        Page<GolfClub> clubsPage = clubRepository.findAll(
                PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("id")));
        if (clubsPage.getTotalPages() > 0 && clubsPage.getNumber() >= clubsPage.getTotalPages()) {
            // page number past the end (e.g. after deleting the last club on the last page)
            clubsPage = clubRepository.findAll(
                    PageRequest.of(clubsPage.getTotalPages() - 1, PAGE_SIZE, Sort.by("id")));
        }
        model.addAttribute("clubsPage", clubsPage);
        return "admin/clubs";
    }

    @GetMapping("/clubs/{id}/edit")
    public String editClub(@PathVariable Long id, Model model) {
        model.addAttribute("club", findClub(id));
        addOptions(model);
        return "admin/club-edit";
    }

    @PostMapping("/clubs/{id}/edit")
    public String updateClub(@PathVariable Long id,
                             @Valid @ModelAttribute("club") GolfClub form,
                             BindingResult result,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        GolfClub existing = findClub(id);
        if (!result.hasErrors() && clubRepository.isDuplicate(form, id)) {
            result.rejectValue("model", "duplicate",
                    "This club is already in the locker (same brand, model, type and release year).");
        }
        if (result.hasErrors()) {
            addOptions(model);
            return "admin/club-edit";
        }
        existing.updateFrom(form);
        clubRepository.save(existing);
        redirectAttributes.addFlashAttribute("message",
                "Club #" + id + " was updated.");
        return "redirect:/admin/clubs";
    }

    @PostMapping("/clubs/{id}/delete")
    public String deleteClub(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        GolfClub club = findClub(id);
        clubRepository.delete(club);
        redirectAttributes.addFlashAttribute("message",
                "Club #" + id + " (" + club.getBrand().getDisplayName() + " " + club.getModel() + ") was deleted.");
        return "redirect:/admin/clubs";
    }

    // ---------- Manage users ----------

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("users", userRepository.findAll(Sort.by("id")));
        model.addAttribute("roles", Role.values());
        return "admin/users";
    }

    @PostMapping("/users/{id}/role")
    public String changeRole(@PathVariable Long id,
                             @RequestParam Role role,
                             @AuthenticationPrincipal User me,
                             RedirectAttributes redirectAttributes) {
        User user = findUser(id);
        if (user.getId().equals(me.getId())) {
            redirectAttributes.addFlashAttribute("error", "You can not change your own role.");
            return "redirect:/admin/users";
        }
        user.setRole(role);
        userRepository.save(user);
        expireSessions(user.getId());   // sign them out so the new role takes effect on their next login
        redirectAttributes.addFlashAttribute("message",
                user.getUsername() + " is now a " + role.getDisplayName()
                        + ". If they were logged in, they have been signed out so the new role takes effect.");
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggleEnabled(@PathVariable Long id,
                                @AuthenticationPrincipal User me,
                                RedirectAttributes redirectAttributes) {
        User user = findUser(id);
        if (user.getId().equals(me.getId())) {
            redirectAttributes.addFlashAttribute("error", "You can not disable your own account.");
            return "redirect:/admin/users";
        }
        user.setEnabled(!user.isEnabled());
        userRepository.save(user);
        if (!user.isEnabled()) {
            expireSessions(user.getId());   // a disabled user is signed out immediately
        }
        redirectAttributes.addFlashAttribute("message",
                user.getUsername() + (user.isEnabled() ? " was enabled." : " was disabled and can no longer log in."));
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/delete")
    @Transactional
    public String deleteUser(@PathVariable Long id,
                             @AuthenticationPrincipal User me,
                             RedirectAttributes redirectAttributes) {
        User user = findUser(id);
        if (user.getId().equals(me.getId())) {
            redirectAttributes.addFlashAttribute("error", "You can not delete your own account.");
            return "redirect:/admin/users";
        }
        clubRepository.detachFromUser(user);   // keep their clubs, just remove the owner
        userRepository.delete(user);
        expireSessions(user.getId());          // a deleted user can not keep using an old session
        redirectAttributes.addFlashAttribute("message",
                "User " + user.getUsername() + " was deleted. Their clubs stay in the catalogue.");
        return "redirect:/admin/users";
    }

    // ---------- helpers ----------

    /**
     * Expires every active session belonging to the given user. Their next request is sent to
     * /login?expired. Compared by id, because the logged-in principal is a different User object.
     */
    private void expireSessions(Long userId) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof User u && userId.equals(u.getId())) {
                for (SessionInformation info : sessionRegistry.getAllSessions(principal, false)) {
                    info.expireNow();
                }
            }
        }
    }

    private GolfClub findClub(Long id) {
        return clubRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club not found"));
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void addOptions(Model model) {
        model.addAttribute("brands", Brand.values());
        model.addAttribute("types", ClubType.values());
    }
}
