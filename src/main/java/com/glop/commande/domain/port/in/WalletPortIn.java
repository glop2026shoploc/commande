package com.glop.commande.domain.port.in;

import com.glop.commande.domain.model.WalletModel;

import java.math.BigDecimal;
import java.util.UUID;

public interface WalletPortIn {
    WalletModel getWallet(UUID clientId);

    WalletModel rechargeWallet(UUID clientId, BigDecimal amount);
}
