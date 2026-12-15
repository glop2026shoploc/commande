package com.glop.commande.out.fidelity.payload;

/** Réponse de GET /clients/{clientId}/points du service fidelity. */
public record PointsBalanceResponse(Integer pointsBalance) {
}
