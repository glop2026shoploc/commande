package com.glop.commande.in.restapi.mapper;

import com.glop.commande.domain.model.CartLineModel;
import com.glop.commande.domain.model.CartModel;
import com.glop.commande.domain.model.OrderStatus;
import com.glop.commande.in.restapi.payload.cart.CartItemPayload;
import com.glop.commande.in.restapi.payload.cart.CartPayload;
import org.springframework.stereotype.Component;

@Component
public class CartInMapper {

    public CartPayload toPayload(CartModel cart) {
        return new CartPayload(
                cart.getOrderId(),
                cart.getShopId(),
                OrderStatus.CART.name(),
                cart.getLines().stream().map(this::toPayload).toList(),
                cart.itemCount(),
                cart.total(),
                cart.hasUnavailableItems());
    }

    private CartItemPayload toPayload(CartLineModel line) {
        return new CartItemPayload(
                line.getProductId(),
                line.getProductName(),
                line.getQuantity(),
                line.getUnitPrice(),
                line.getUnitPoints(),
                line.lineTotal(),
                line.isAvailable(),
                line.getAvailableQuantity() == null ? 0 : line.getAvailableQuantity());
    }
}
