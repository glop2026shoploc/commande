package com.glop.commande.in.restapi.payload.cart;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(name = "AddCartItemRequest", description = "Article à ajouter au panier")
public record AddCartItemRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID shopId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID productId,
        @Schema(description = "Nombre d'exemplaires à ajouter (1 par défaut)", example = "1") Integer quantity
) {
}
