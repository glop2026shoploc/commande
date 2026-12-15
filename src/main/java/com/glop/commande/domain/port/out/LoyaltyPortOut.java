package com.glop.commande.domain.port.out;

import java.util.UUID;

/** Compte de fidélité du client, tenu par le service fidelity. */
public interface LoyaltyPortOut {
    /** Solde de points du client, 0 s'il n'a pas encore de compte fidélité. */
    int getPointsBalance(UUID clientId);

    /** Débite les points d'une commande payée en points. */
    void spendPoints(UUID clientId, UUID shopId, UUID orderId, int points);

    /** Crédite les points gagnés par une commande payée en argent. */
    void earnPoints(UUID clientId, UUID shopId, UUID orderId, int points);
}
