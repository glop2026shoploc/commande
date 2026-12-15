package com.glop.commande.in.restapi.payload.cart;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(name = "CartItem", description = "Article du panier")
public record CartItemPayload(
        UUID productId,
        @Schema(example = "Croissant") String name,
        @Schema(example = "2") int quantity,
        @Schema(example = "1.20") BigDecimal unitPrice,
        @Schema(description = "Prix en points, null si non payable en points", example = "12") Integer unitPoints,
        @Schema(example = "2.40") BigDecimal lineTotal,
        @Schema(description = "false si le stock du commerçant ne couvre plus la quantité demandée") boolean available,
        @Schema(description = "Stock actuel chez le commerçant", example = "10") int availableQuantity
) {
}
