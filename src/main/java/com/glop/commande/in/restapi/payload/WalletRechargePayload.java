package com.glop.commande.in.restapi.payload;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(name = "WalletRecharge", description = "Montant à ajouter au portefeuille")
public class WalletRechargePayload {
    @Schema(description = "Montant en euros", example = "20.00")
    private BigDecimal amount;
}
