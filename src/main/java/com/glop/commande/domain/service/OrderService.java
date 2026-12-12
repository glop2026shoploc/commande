package com.glop.commande.domain.service;

import com.glop.commande.domain.model.OrderModel;
import com.glop.commande.domain.model.OrderStatus;
import com.glop.commande.domain.port.in.OrderPortIn;
import com.glop.commande.domain.port.out.OrderPortOut;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService implements OrderPortIn {
    private final OrderPortOut orderPortOut;

    @Override
    public List<OrderModel> listClientOrders(UUID clientId) {
        return orderPortOut.findByClientId(clientId);
    }

    @Override
    public OrderModel getClientOrder(UUID clientId, UUID orderId) {
        OrderModel order = orderPortOut.findByIdAndClientId(orderId, clientId);
        if (order == null || order.getStatus() == OrderStatus.CART) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable.");
        }
        return order;
    }
}
