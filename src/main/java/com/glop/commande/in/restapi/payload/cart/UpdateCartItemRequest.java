package com.glop.commande.in.restapi.payload.cart;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "UpdateCartItemRequest", description = "Nouvelle quantité d'un article du panier")
public record UpdateCartItemRequest(
        @Schema(description = "0 retire l'article du panier", example = "2",
                requiredMode = Schema.RequiredMode.REQUIRED) Integer quantity
) {
}
