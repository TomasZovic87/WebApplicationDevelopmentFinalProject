package com.zovic.fittingservice.controller;

import com.zovic.fittingservice.dto.FittingRequest;
import com.zovic.fittingservice.model.ClubType;
import com.zovic.fittingservice.model.FittingSession;
import com.zovic.fittingservice.service.FittingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * CRUD for fitting sessions.
 *
 *   GET    /api/fittings                list (optional ?clubId= &clubType= &golfer= &limit=)
 *   GET    /api/fittings/{id}           one session
 *   POST   /api/fittings                create  -> 201 Created + Location header
 *   PUT    /api/fittings/{id}           replace -> 200 (re-scored)
 *   DELETE /api/fittings/{id}           delete  -> 204
 */
@RestController
@RequestMapping("/api/fittings")
public class FittingController {

    private final FittingService service;

    public FittingController(FittingService service) {
        this.service = service;
    }

    @GetMapping
    public List<FittingSession> list(@RequestParam(required = false) Long clubId,
                                     @RequestParam(required = false) ClubType clubType,
                                     @RequestParam(required = false) String golfer,
                                     @RequestParam(required = false) Integer limit) {
        List<FittingSession> sessions = service.search(clubId, clubType, golfer);
        if (limit != null && limit > 0 && limit < sessions.size()) {
            return sessions.subList(0, limit);
        }
        return sessions;
    }

    @GetMapping("/{id}")
    public FittingSession get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<FittingSession> create(@Valid @RequestBody FittingRequest request) {
        FittingSession saved = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(saved);
    }

    @PutMapping("/{id}")
    public FittingSession update(@PathVariable Long id, @Valid @RequestBody FittingRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
