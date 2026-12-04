package com.glop.commande.in.restapi.payload;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(name = "Wallet", description = "Portefeuille du client connecté")
public class WalletPayload {
    @Schema(description = "Solde en euros", example = "42.50")
    private BigDecimal balance;
}
