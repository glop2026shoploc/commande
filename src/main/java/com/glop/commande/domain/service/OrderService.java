package com.glop.commande.domain.service;

import com.glop.commande.domain.model.OrderModel;
import com.glop.commande.domain.port.in.OrderPortIn;
import com.glop.commande.domain.port.out.OrderPortOut;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}
