package com.glop.commande.out.postgresdb.adapter;

import com.glop.commande.domain.model.OrderModel;
import com.glop.commande.domain.port.out.OrderPortOut;
import com.glop.commande.out.postgresdb.mapper.OrderOutMapper;
import com.glop.commande.out.postgresdb.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OrderAdapterOut implements OrderPortOut {
    private final OrderRepository orderRepository;
    private final OrderOutMapper orderOutMapper;

    @Override
    public List<OrderModel> findByClientId(UUID clientId) {
        return orderOutMapper.toOrderModels(orderRepository.findByClientIdOrderByCreatedAtDesc(clientId));
    }

    @Override
    public OrderModel findByIdAndClientId(UUID orderId, UUID clientId) {
        return orderOutMapper.toOrderModel(orderRepository.findByOrderIdAndClientId(orderId, clientId));
    }
}
