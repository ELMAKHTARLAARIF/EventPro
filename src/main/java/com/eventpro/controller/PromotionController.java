package com.eventpro.controller;

import com.eventpro.dto.event.EvenementAvecPromotionsDTO;
import com.eventpro.dto.promotion.PromotionRequestDTO;
import com.eventpro.dto.promotion.PromotionResponseDTO;
import com.eventpro.dto.promotion.PromotionUpdateDTO;
import com.eventpro.security.AppUserPrincipal;
import com.eventpro.service.PromotionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PromotionController {

    private final PromotionService promotionService;

    public PromotionController(PromotionService promotionService) {
        this.promotionService = promotionService;
    }

    @GetMapping("/evenements/avec-promotions")
    public ResponseEntity<List<EvenementAvecPromotionsDTO>> evenementsAvecPromotions() {
        return ResponseEntity.ok(promotionService.findEvenementsAvecPromotions());
    }

    @PostMapping("/evenements/{evenementId}/promotions")
    public ResponseEntity<PromotionResponseDTO> create(@PathVariable Long evenementId,
                                                       @Valid @RequestBody PromotionRequestDTO dto,
                                                       @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(201).body(promotionService.create(evenementId, dto, principal.getId(), principal.isAdmin()));
    }

    @GetMapping("/evenements/{evenementId}/promotions")
    public ResponseEntity<List<PromotionResponseDTO>> findByEvenement(@PathVariable Long evenementId) {
        return ResponseEntity.ok(promotionService.findByEvenement(evenementId));
    }

    @GetMapping("/evenements/{evenementId}/promotions/actives")
    public ResponseEntity<List<PromotionResponseDTO>> findActives(@PathVariable Long evenementId) {
        return ResponseEntity.ok(promotionService.findActives(evenementId));
    }

    @GetMapping("/evenements/{evenementId}/promotions/code/{code}")
    public ResponseEntity<PromotionResponseDTO> verifierCode(@PathVariable Long evenementId, @PathVariable String code) {
        return ResponseEntity.ok(promotionService.verifierCode(evenementId, code));
    }

    @GetMapping("/evenements/{evenementId}/promotions/{promotionId}")
    public ResponseEntity<PromotionResponseDTO> findOne(@PathVariable Long evenementId, @PathVariable Long promotionId) {
        return ResponseEntity.ok(promotionService.findOne(evenementId, promotionId));
    }

    @PutMapping("/evenements/{evenementId}/promotions/{promotionId}")
    public ResponseEntity<PromotionResponseDTO> update(@PathVariable Long evenementId,
                                                       @PathVariable Long promotionId,
                                                       @Valid @RequestBody PromotionUpdateDTO dto,
                                                       @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(promotionService.update(evenementId, promotionId, dto, principal.getId(), principal.isAdmin()));
    }

    @DeleteMapping("/evenements/{evenementId}/promotions/{promotionId}")
    public ResponseEntity<Void> delete(@PathVariable Long evenementId,
                                       @PathVariable Long promotionId,
                                       @AuthenticationPrincipal AppUserPrincipal principal) {
        promotionService.delete(evenementId, promotionId, principal.getId(), principal.isAdmin());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/organisateurs/me/promotions")
    public ResponseEntity<List<PromotionResponseDTO>> myPromotions(@AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(promotionService.findByOrganisateur(principal.getId()));
    }

    @GetMapping("/organisateurs/{organisateurId}/promotions")
    public ResponseEntity<List<PromotionResponseDTO>> findByOrganisateur(@PathVariable Long organisateurId) {
        return ResponseEntity.ok(promotionService.findByOrganisateur(organisateurId));
    }
}