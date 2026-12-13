package com.eventpro.controller;

import com.eventpro.dto.remboursement.RemboursementRequestDTO;
import com.eventpro.dto.remboursement.RemboursementResponseDTO;
import com.eventpro.security.AppUserPrincipal;
import com.eventpro.service.RemboursementService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations/{reservationId}/remboursements")
public class RemboursementController {

    private final RemboursementService remboursementService;

    public RemboursementController(RemboursementService remboursementService) {
        this.remboursementService = remboursementService;
    }

    @PostMapping
    public ResponseEntity<RemboursementResponseDTO> demander(@PathVariable Long reservationId, @Valid @RequestBody RemboursementRequestDTO dto, @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.status(201).body(remboursementService.demander(reservationId, dto, principal.getId(), principal.isAdmin()));
    }

    @GetMapping
    public ResponseEntity<List<RemboursementResponseDTO>> findByReservation(@PathVariable Long reservationId, @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(remboursementService.findByReservation(reservationId, principal.getId(), principal.isAdmin()));
    }
}