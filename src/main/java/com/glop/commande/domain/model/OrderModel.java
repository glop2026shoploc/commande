package com.glop.commande.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderModel {
    private UUID orderId;
    private UUID clientId;
    private UUID shopId;
    private OrderStatus status;
    private OffsetDateTime createdAt;
    private OffsetDateTime readyAt;
    private OffsetDateTime pickupDeadline;
    private OffsetDateTime collectedAt;
    private BigDecimal totalPrice;
    private String pickupCode;
    private List<OrderLineModel> lines;
}
