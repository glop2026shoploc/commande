package com.glop.commande.in.restapi.payload;

import com.glop.commande.domain.model.OrderStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Schema(name = "Order", description = "Commande d'un client dans un commerce")
public class OrderPayload {
    private UUID orderId;
    private UUID shopId;
    @Schema(example = "READY")
    private OrderStatus status;
    private OffsetDateTime createdAt;
    @Schema(description = "null tant que la commande n'est pas prête")
    private OffsetDateTime readyAt;
    @Schema(description = "Date limite de retrait, null tant que la commande n'est pas prête")
    private OffsetDateTime pickupDeadline;
    @Schema(description = "null tant que la commande n'est pas récupérée")
    private OffsetDateTime collectedAt;
    @Schema(description = "Montant payé avec le portefeuille (0 si la commande est payée en points)", example = "9.60")
    private BigDecimal totalPrice;
    @Schema(description = "Code à donner au commerçant lors du retrait", example = "562917")
    private String pickupCode;
    private List<OrderLinePayload> lines;
}
