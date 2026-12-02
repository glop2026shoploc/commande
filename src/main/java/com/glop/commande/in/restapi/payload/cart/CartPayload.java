package com.glop.commande.in.restapi.payload.cart;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Schema(name = "Cart", description = "Panier du client connecté (commande au statut CART)")
public record CartPayload(
        @Schema(description = "null si le panier est vide") UUID orderId,
        @Schema(description = "Commerçant de tous les articles, null si le panier est vide") UUID shopId,
        @Schema(example = "CART") String status,
        List<CartItemPayload> items,
        @Schema(description = "Nombre total d'articles", example = "3") int itemCount,
        @Schema(description = "Total des articles disponibles", example = "4.90") BigDecimal total,
        @Schema(description = "true si au moins un article n'est plus disponible") boolean hasUnavailableItems
) {
}
