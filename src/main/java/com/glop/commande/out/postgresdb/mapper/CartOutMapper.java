package com.glop.commande.out.postgresdb.mapper;

import com.glop.commande.domain.model.CartLineModel;
import com.glop.commande.domain.model.CartModel;
import com.glop.commande.out.postgresdb.entity.OrderEntity;
import com.glop.commande.out.postgresdb.entity.OrderLineEntity;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;

@Component
public class CartOutMapper {

    public CartModel toModel(OrderEntity order) {
        return CartModel.builder()
                .orderId(order.getOrderId())
                .clientId(order.getClientId())
                .shopId(order.getShopId())
                .lines(new ArrayList<>(order.getLines().stream()
                        .sorted(Comparator.comparing(OrderLineEntity::getProductName))
                        .map(this::toModel)
                        .toList()))
                .build();
    }

    private CartLineModel toModel(OrderLineEntity line) {
        return CartLineModel.builder()
                .productId(line.getProductId())
                .productName(line.getProductName())
                .quantity(line.getQuantity())
                .unitPrice(line.getUnitPrice())
                .unitPoints(line.getUnitPoints())
                .build();
    }
}
