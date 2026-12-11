package com.glop.commande.in.restapi.payload;

import com.glop.commande.domain.model.PaymentMode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Schema(name = "OrderLine", description = "Produit d'une commande")
public class OrderLinePayload {
    private UUID orderLineId;
    private UUID productId;
    @Schema(example = "Croissant pur beurre")
    private String productName;
    @Schema(example = "2")
    private Integer quantity;
    @Schema(example = "WALLET")
    private PaymentMode paymentMode;
    @Schema(example = "1.60")
    private BigDecimal unitPrice;
    @Schema(description = "Prix unitaire en points, null si le produit ne peut pas être payé en points", example = "15")
    private Integer unitPoints;
}
