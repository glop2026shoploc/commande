package com.glop.commande.out.fidelity.payload;

import java.util.UUID;

/** Corps de POST /clients/{clientId}/points/spend et /earn du service fidelity. */
public record PointsOperationRequest(UUID shopId, UUID orderId, int points) {
}
