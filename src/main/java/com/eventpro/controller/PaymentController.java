package com.eventpro.controller;

import com.eventpro.dto.payment.PaymentResponseDTO;
import com.eventpro.security.AppUserPrincipal;
import com.eventpro.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/reservations/{reservationId}/paiement")
    public ResponseEntity<PaymentResponseDTO> findByReservation(@PathVariable Long reservationId, @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(paymentService.findByReservation(reservationId, principal.getId(), principal.isAdmin()));
    }

    @GetMapping("/paiements/cle/{cleIdempotence}")
    public ResponseEntity<PaymentResponseDTO> findByCleIdempotence(@PathVariable String cleIdempotence, @AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(paymentService.findByCleIdempotence(cleIdempotence, principal.getId(), principal.isAdmin()));
    }
}