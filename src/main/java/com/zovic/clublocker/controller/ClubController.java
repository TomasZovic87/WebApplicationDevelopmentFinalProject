package com.zovic.clublocker.controller;

import com.zovic.clublocker.fitting.FittingClient;
import com.zovic.clublocker.model.Brand;
import com.zovic.clublocker.model.ClubType;
import com.zovic.clublocker.model.GolfClub;
import com.zovic.clublocker.model.User;
import com.zovic.clublocker.repository.GolfClubRepository;
import com.zovic.clublocker.repository.GolfClubSpecs;
import com.zovic.clublocker.repository.UserRepository;
import com.zovic.clublocker.security.ClubPermissions;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

@Controller
@RequestMapping("/clubs")
public class ClubController {

    private static final int PAGE_SIZE = 8;
    // Only these fields may be used for sorting (prevents sorting on arbitrary properties)
    private static final Set<String> SORT_FIELDS =
            Set.of("createdAt", "brand", "model", "releaseYear", "price");

    private final GolfClubRepository repository;
    private final UserRepository userRepository;
    private final ClubPermissions permissions;
    private final FittingClient fittingClient;

    public ClubController(GolfClubRepository repository,
                          UserRepository userRepository,
                          ClubPermissions permissions,
                          FittingClient fittingClient) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.permissions = permissions;
        this.fittingClient = fittingClient;
    }

    /**
     * Trim text input, and only let the form bind the fields we expect
     * (stops someone posting extra fields such as id or createdBy).
     */
    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
        binder.setAllowedFields("brand", "model", "clubType", "releaseYear", "loft", "price", "notes");
    }

    // ---------- List with filter, sort and pagination (public) ----------

    @GetMapping
    public String list(@RequestParam(required = false) Brand brand,
                       @RequestParam(required = false) ClubType type,
                       @RequestParam(required = false) Integer minYear,
                       @RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "createdAt") String sort,
                       @RequestParam(defaultValue = "desc") String dir,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {

        String sortField = SORT_FIELDS.contains(sort) ? sort : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(dir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort order = Sort.by(direction, sortField).and(Sort.by(Sort.Direction.ASC, "id"));
        Pageable pageable = PageRequest.of(Math.max(page, 0), PAGE_SIZE, order);

        Page<GolfClub> clubsPage =
                repository.findAll(GolfClubSpecs.filter(brand, type, minYear, q), pageable);
        // A page number past the end (old bookmark, typed URL, or the last club on a page deleted)
        // shows the last real page instead of an empty table that says "no clubs match"
        if (clubsPage.getTotalPages() > 0 && clubsPage.getNumber() >= clubsPage.getTotalPages()) {
            pageable = PageRequest.of(clubsPage.getTotalPages() - 1, PAGE_SIZE, order);
            clubsPage = repository.findAll(GolfClubSpecs.filter(brand, type, minYear, q), pageable);
        }

        model.addAttribute("clubsPage", clubsPage);
        model.addAttribute("brands", Brand.values());
        model.addAttribute("types", ClubType.values());
        model.addAttribute("brand", brand);
        model.addAttribute("type", type);
        model.addAttribute("minYear", minYear);
        model.addAttribute("q", q);
        model.addAttribute("sort", sortField);
        model.addAttribute("dir", direction == Sort.Direction.ASC ? "asc" : "desc");
        return "clubs/list";
    }

    // ---------- Add (any logged-in user) ----------

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("club", new GolfClub());
        prepareForm(model, "/clubs", "Add a club", "Save club", "new");
        return "clubs/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("club") GolfClub club,
                         BindingResult result,
                         Model model,
                         @AuthenticationPrincipal User principal,
                         RedirectAttributes redirectAttributes) {
        rejectDuplicate(club, null, result);
        if (result.hasErrors()) {
            prepareForm(model, "/clubs", "Add a club", "Save club", "new");
            return "clubs/form";
        }
        club.setCreatedBy(userRepository.getReferenceById(principal.getId()));
        GolfClub saved = repository.save(club);
        redirectAttributes.addFlashAttribute("message",
                "Saved! " + saved.getBrand().getDisplayName() + " " + saved.getModel()
                        + " is now in your locker.");
        return "redirect:/clubs/" + saved.getId();
    }

    // ---------- Detail (public; fitting data from the Fitting Service for logged-in users) ----------

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Authentication auth, Model model) {
        GolfClub club = find(id);
        model.addAttribute("club", club);
        // auth is null for anonymous visitors, who do not see fitting data (it names golfers)
        if (auth != null && club.getClubType() != ClubType.PUTTER) {
            model.addAttribute("fittings", fittingClient.forClub(id));
            model.addAttribute("serviceUrl", fittingClient.getBaseUrl());
        }
        return "clubs/detail";
    }

    // ---------- Edit (ADMIN, FITTER, or the GOLFER who owns the club) ----------

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Authentication auth, Model model) {
        GolfClub club = find(id);
        requireEdit(auth, club);
        model.addAttribute("club", club);
        prepareForm(model, "/clubs/" + id + "/edit", "Edit club", "Save changes", "clubs");
        return "clubs/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("club") GolfClub form,
                         BindingResult result,
                         Authentication auth,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        GolfClub existing = find(id);
        requireEdit(auth, existing);
        rejectDuplicate(form, id, result);
        if (result.hasErrors()) {
            prepareForm(model, "/clubs/" + id + "/edit", "Edit club", "Save changes", "clubs");
            return "clubs/form";
        }
        existing.updateFrom(form);
        repository.save(existing);
        redirectAttributes.addFlashAttribute("message", "Changes saved.");
        return "redirect:/clubs/" + id;
    }

    // ---------- Delete (ADMIN, or the GOLFER who owns the club; FITTER can not) ----------

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, Authentication auth,
                         RedirectAttributes redirectAttributes) {
        GolfClub club = find(id);
        if (!permissions.canDelete(auth, club)) {
            throw new AccessDeniedException("You are not allowed to delete this club.");
        }
        repository.delete(club);
        redirectAttributes.addFlashAttribute("message",
                club.getBrand().getDisplayName() + " " + club.getModel() + " was deleted.");
        return "redirect:/clubs";
    }

    // ---------- helpers ----------

    /** Same brand, model, type and year already in the catalogue (ignoring the club being edited). */
    private void rejectDuplicate(GolfClub club, Long editingId, BindingResult result) {
        if (!result.hasErrors() && repository.isDuplicate(club, editingId)) {
            result.rejectValue("model", "duplicate",
                    "This club is already in the locker (same brand, model, type and release year).");
        }
    }

    private GolfClub find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club not found"));
    }

    private void requireEdit(Authentication auth, GolfClub club) {
        if (!permissions.canEdit(auth, club)) {
            throw new AccessDeniedException("You are not allowed to edit this club.");
        }
    }

    private void prepareForm(Model model, String action, String title, String submitLabel, String navActive) {
        model.addAttribute("brands", Brand.values());
        model.addAttribute("types", ClubType.values());
        model.addAttribute("formAction", action);
        model.addAttribute("formTitle", title);
        model.addAttribute("submitLabel", submitLabel);
        model.addAttribute("navActive", navActive);
    }
}
