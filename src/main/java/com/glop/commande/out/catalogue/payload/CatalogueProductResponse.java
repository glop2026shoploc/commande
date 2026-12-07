package com.glop.commande.out.catalogue.payload;

import java.math.BigDecimal;
import java.util.UUID;

/** GET /shops/{shopId}/products du service catalogue. */
public record CatalogueProductResponse(
        UUID productId,
        String name,
        Integer quantity,
        BigDecimal price,
        Integer pointsPrice,
        Integer earnedPoints
) {
}
