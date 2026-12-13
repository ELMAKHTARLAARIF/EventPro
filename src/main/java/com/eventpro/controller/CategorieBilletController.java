package com.eventpro.controller;

import com.eventpro.dto.category_billet.CategorieBilletRequestDTO;
import com.eventpro.dto.category_billet.CategorieBilletResponseDTO;
import com.eventpro.security.AppUserPrincipal;
import com.eventpro.service.CategorieBilletService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evenements/{evenementId}/categories")
public class CategorieBilletController {

    private final CategorieBilletService categorieService;

    public CategorieBilletController(CategorieBilletService categorieService) {
        this.categorieService = categorieService;
    }

    @PostMapping
    public ResponseEntity<CategorieBilletResponseDTO> create(@PathVariable Long evenementId, @Valid @RequestBody CategorieBilletRequestDTO dto, @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(201).body(categorieService.create(evenementId, dto, principal.getId(), principal.isAdmin()));
    }

    @GetMapping
    public ResponseEntity<List<CategorieBilletResponseDTO>> findByEvenement(@PathVariable Long evenementId) {
        return ResponseEntity.ok(categorieService.findByEvenement(evenementId));
    }

    @GetMapping("/{categorieId}")
    public ResponseEntity<CategorieBilletResponseDTO> findOne(@PathVariable Long evenementId, @PathVariable Long categorieId) {
        return ResponseEntity.ok(categorieService.findOne(evenementId, categorieId));
    }

    @PutMapping("/{categorieId}")
    public ResponseEntity<CategorieBilletResponseDTO> update(@PathVariable Long evenementId, @PathVariable Long categorieId, @Valid @RequestBody CategorieBilletRequestDTO dto, @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(categorieService.update(evenementId, categorieId, dto, principal.getId(), principal.isAdmin()));
    }

    @DeleteMapping("/{categorieId}")
    public ResponseEntity<Void> delete(@PathVariable Long evenementId, @PathVariable Long categorieId, @AuthenticationPrincipal AppUserPrincipal principal) {
        categorieService.delete(evenementId, categorieId, principal.getId(), principal.isAdmin());
        return ResponseEntity.noContent().build();
    }
}