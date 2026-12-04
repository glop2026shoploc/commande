package com.glop.commande.domain.port.out;

import com.glop.commande.domain.model.WalletModel;

import java.util.UUID;

public interface WalletPortOut {
    /** null si le client n'a pas encore de portefeuille */
    WalletModel findByClientId(UUID clientId);

    /** Crée le portefeuille s'il n'existe pas encore */
    WalletModel save(WalletModel wallet);
}
