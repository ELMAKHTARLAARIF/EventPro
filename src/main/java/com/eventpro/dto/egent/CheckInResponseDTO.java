package com.eventpro.dto.egent;

import com.eventpro.enums.ResultatControle;
import com.eventpro.enums.StatutBillet;

import java.time.LocalDateTime;

public record CheckInResponseDTO(

        String code,

        StatutBillet statutBillet,

        String categorieNom,

        Long evenementId,

        String evenementTitre,

        String porteur,

        ResultatControle resultat,

        LocalDateTime dateControle,

        String message

) {
}
