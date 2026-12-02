package com.glop.commande.in.restapi.exception;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.ZoneId;
import java.time.ZonedDateTime;

@Schema(name = "ErrorResponse", description = "Erreur renvoyée par l'API")
public record ErrorResponse(
        @Schema(description = "Code stable de l'erreur", example = "PRODUCT_UNAVAILABLE") String code,
        @Schema(description = "Message lisible par l'utilisateur", example = "Croissant n'est plus disponible.") String message,
        ZonedDateTime timestamp
) {
    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(code, message, ZonedDateTime.now(ZoneId.of("Europe/Paris")));
    }
}
