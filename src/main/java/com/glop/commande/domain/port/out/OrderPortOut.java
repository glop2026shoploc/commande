package com.glop.commande.domain.port.out;

import com.glop.commande.domain.model.OrderModel;

import java.util.List;
import java.util.UUID;

public interface OrderPortOut {
    /** Commandes du client avec leurs lignes, de la plus récente à la plus ancienne. */
    List<OrderModel> findByClientId(UUID clientId);
}
