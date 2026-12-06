package com.glop.commande.domain.port.in;

import com.glop.commande.domain.model.OrderModel;

import java.util.List;
import java.util.UUID;

public interface OrderPortIn {
    /** Commandes du client, de la plus récente à la plus ancienne. */
    List<OrderModel> listClientOrders(UUID clientId);
}
