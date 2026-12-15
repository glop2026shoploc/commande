package com.glop.commande.domain.port.out;

import com.glop.commande.domain.model.OrderModel;

import java.util.List;
import java.util.UUID;

public interface OrderPortOut {
    List<OrderModel> findByClientId(UUID clientId);

    OrderModel findByIdAndClientId(UUID orderId, UUID clientId);
}
