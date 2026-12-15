package com.glop.commande.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

/** Produit renvoyé par le service catalogue. */
public record CatalogueProductModel(
        UUID productId,
        String name,
        BigDecimal price,
        Integer pointsPrice,
        Integer quantity
) {
    public int stock() {
        return quantity == null ? 0 : quantity;
    }
}
