package com.glop.commande.domain.port.in;

import com.glop.commande.domain.model.OrderModel;

import java.util.List;
import java.util.UUID;

public interface OrderPortIn {
    List<OrderModel> listClientOrders(UUID clientId);

    OrderModel getClientOrder(UUID clientId, UUID orderId);
}
