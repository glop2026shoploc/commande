package com.glop.commande.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Panier d'un client : commande au statut {@link OrderStatus#CART}.
 * Tous les articles viennent du même commerce ({@link #shopId}).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartModel {
    private UUID orderId;
    private UUID clientId;
    private UUID shopId;
    @Builder.Default
    private List<CartLineModel> lines = new ArrayList<>();

    public static CartModel empty(UUID clientId) {
        return CartModel.builder().clientId(clientId).build();
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    public Optional<CartLineModel> findLine(UUID productId) {
        return lines.stream().filter(line -> line.getProductId().equals(productId)).findFirst();
    }

    /** Montant à payer : seuls les articles encore disponibles sont comptés. */
    public BigDecimal total() {
        return lines.stream()
                .filter(CartLineModel::isAvailable)
                .map(CartLineModel::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal totalOfAllLines() {
        return lines.stream().map(CartLineModel::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean hasUnavailableItems() {
        return lines.stream().anyMatch(line -> !line.isAvailable());
    }

    public int itemCount() {
        return lines.stream().mapToInt(CartLineModel::getQuantity).sum();
    }
}
