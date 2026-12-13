package com.eventpro.controller;

import com.eventpro.dto.event.EventRequestDTO;
import com.eventpro.dto.event.EventResponseDTO;
import com.eventpro.security.AppUserPrincipal;
import com.eventpro.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping("/evenements")
    public ResponseEntity<EventResponseDTO> create(@Valid @RequestBody EventRequestDTO dto, @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(201).body(eventService.create(dto, principal.getId(), principal.isAdmin()));
    }

    @GetMapping("/evenements")
    public ResponseEntity<List<EventResponseDTO>> findAll() {
        return ResponseEntity.ok(eventService.findAll());
    }

    @GetMapping("/evenements/{id}")
    public ResponseEntity<EventResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.findById(id));
    }

    // my events: the organizer id comes from the token
    @GetMapping("/organisateurs/me/evenements")
    public ResponseEntity<List<EventResponseDTO>> myEvents(@AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(eventService.findByOrganisateur(principal.getId()));
    }

    // events of any organizer: ADMIN only (enforced in SecurityConfig)
    @GetMapping("/organisateurs/{organisateurId}/evenements")
    public ResponseEntity<List<EventResponseDTO>> findByOrganisateur(@PathVariable Long organisateurId) {
        return ResponseEntity.ok(eventService.findByOrganisateur(organisateurId));
    }

    @PutMapping("/evenements/{id}")
    public ResponseEntity<EventResponseDTO> update(@PathVariable Long id, @Valid @RequestBody EventRequestDTO dto, @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(eventService.update(id, dto, principal.getId(), principal.isAdmin()));
    }

    @PatchMapping("/evenements/{id}/publier")
    public ResponseEntity<EventResponseDTO> publier(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(eventService.publier(id, principal.getId(), principal.isAdmin()));
    }

    @PatchMapping("/evenements/{id}/annuler")
    public ResponseEntity<EventResponseDTO> annuler(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(eventService.annuler(id, principal.getId(), principal.isAdmin()));
    }

    @DeleteMapping("/evenements/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal AppUserPrincipal principal) {
        eventService.delete(id, principal.getId(), principal.isAdmin());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/evenements/a-venir")
    public ResponseEntity<List<EventResponseDTO>> aVenir() {
        return ResponseEntity.ok(eventService.findAVenir());
    }

    @GetMapping("/evenements/en-vente")
    public ResponseEntity<List<EventResponseDTO>> enVente() {
        return ResponseEntity.ok(eventService.findEnVente());
    }
}