package com.glop.commande.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderLineModel {
    private UUID orderLineId;
    private UUID productId;
    private String productName;
    private Integer quantity;
    private PaymentMode paymentMode;
    private BigDecimal unitPrice;
    /** null : le produit ne peut pas être payé en points. */
    private Integer unitPoints;
}
