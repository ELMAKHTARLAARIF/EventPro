package com.eventpro.controller;

import com.eventpro.dto.reservation.ReservationRequestDTO;
import com.eventpro.dto.reservation.ReservationResponseDTO;
import com.eventpro.dto.reservation.ReservationUpdateDTO;
import com.eventpro.service.ReservationService;
import jakarta.validation.Valid;
import com.eventpro.security.AppUserPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping("/reservations")
    public ResponseEntity<ReservationResponseDTO> create(
            @Valid @RequestBody ReservationRequestDTO dto,
            @AuthenticationPrincipal AppUserPrincipal principal) {

        return ResponseEntity.status(201).body(reservationService.create(dto, principal.getId()));
    }

    @PutMapping("/reservations/{id}")
    public ResponseEntity<ReservationResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody ReservationUpdateDTO dto,
            @AuthenticationPrincipal AppUserPrincipal principal) {

        return ResponseEntity.ok(reservationService.update(id, dto, principal.getId()));
    }
    @GetMapping("/reservations/me")
    public ResponseEntity<List<ReservationResponseDTO>> mine(
            @AuthenticationPrincipal AppUserPrincipal principal) {

        return ResponseEntity.ok(reservationService.findMine(principal.getId()));
    }

    @GetMapping("/reservations/{id}")
    public ResponseEntity<ReservationResponseDTO> findById(
            @PathVariable Long id,
            @AuthenticationPrincipal AppUserPrincipal principal) {

        return ResponseEntity.ok(reservationService.findMineById(id, principal.getId()));
    }

    @GetMapping("/evenements/{evenementId}/reservations")
    public ResponseEntity<List<ReservationResponseDTO>> findAllByEvenement(@PathVariable Long evenementId) {

        return ResponseEntity.ok(reservationService.findAllByEvenementId(evenementId));
    }
}