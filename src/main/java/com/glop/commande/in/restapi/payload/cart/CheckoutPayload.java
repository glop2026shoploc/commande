package com.glop.commande.in.restapi.payload.cart;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(name = "Checkout", description = "Commande créée par le paiement du panier")
public record CheckoutPayload(
        UUID orderId,
        @Schema(description = "Points de fidélité crédités par ce paiement (0 si payé en points ou si le crédit a échoué)",
                example = "12")
        int earnedPoints
        ) {
}
