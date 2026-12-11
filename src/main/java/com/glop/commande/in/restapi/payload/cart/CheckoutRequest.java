package com.glop.commande.in.restapi.payload.cart;

import com.glop.commande.domain.model.PaymentMode;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "CheckoutRequest", description = "Paiement du panier")
public record CheckoutRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED,
                description = "WALLET : portefeuille, rapporte des points. POINTS : points de fidélité, n'en rapporte pas.",
                example = "WALLET")
        PaymentMode paymentMode
) {
}
