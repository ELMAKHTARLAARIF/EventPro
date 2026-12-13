package com.eventpro.controller;

import com.eventpro.dto.egent.CheckInRequestDTO;
import com.eventpro.dto.egent.CheckInResponseDTO;
import com.eventpro.enums.ResultatControle;
import com.eventpro.security.AppUserPrincipal;
import com.eventpro.service.CheckInService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checkin")
public class CheckInController {

    private final CheckInService checkInService;

    public CheckInController(CheckInService checkInService) {
        this.checkInService = checkInService;
    }

    @PostMapping
    public ResponseEntity<CheckInResponseDTO> scanner(@Valid @RequestBody CheckInRequestDTO dto,
                                                      @AuthenticationPrincipal AppUserPrincipal principal) {

        CheckInResponseDTO resultat = checkInService.scanner(dto, principal.getId(), principal.isAdmin());

        HttpStatus status = resultat.resultat() == ResultatControle.VALIDE ? HttpStatus.OK : HttpStatus.CONFLICT;

        return ResponseEntity.status(status).body(resultat);
    }

    @GetMapping("/{code}")
    public ResponseEntity<CheckInResponseDTO> verifier(@PathVariable String code) {
        return ResponseEntity.ok(checkInService.verifier(code));
    }
}