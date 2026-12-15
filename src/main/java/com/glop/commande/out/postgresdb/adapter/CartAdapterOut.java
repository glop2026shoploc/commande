package com.glop.commande.out.postgresdb.adapter;

import com.glop.commande.domain.exception.CartException;
import com.glop.commande.domain.model.CartLineModel;
import com.glop.commande.domain.model.CartModel;
import com.glop.commande.domain.model.OrderStatus;
import com.glop.commande.domain.model.PaymentMode;
import com.glop.commande.domain.port.out.CartPortOut;
import com.glop.commande.out.postgresdb.entity.OrderEntity;
import com.glop.commande.out.postgresdb.entity.OrderLineEntity;
import com.glop.commande.out.postgresdb.mapper.CartOutMapper;
import com.glop.commande.out.postgresdb.repository.OrderRepository;
import com.glop.commande.out.postgresdb.repository.OrderStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CartAdapterOut implements CartPortOut {

    private final OrderRepository orderRepository;
    private final OrderStatusRepository orderStatusRepository;
    private final CartOutMapper cartOutMapper;

    @Override
    public Optional<CartModel> findByClientId(UUID clientId) {
        return findEntity(clientId).map(cartOutMapper::toModel);
    }

    @Override
    public CartModel save(CartModel cart) {
        OrderEntity order = findEntity(cart.getClientId()).orElseGet(() -> newCart(cart.getClientId()));
        order.setShopId(cart.getShopId());
        order.setTotalPrice(cart.totalOfAllLines());

        Map<UUID, CartLineModel> wanted = cart.getLines().stream()
                .collect(Collectors.toMap(CartLineModel::getProductId, Function.identity()));
        order.getLines().removeIf(line -> !wanted.containsKey(line.getProductId()));
        Map<UUID, OrderLineEntity> existing = order.getLines().stream()
                .collect(Collectors.toMap(OrderLineEntity::getProductId, Function.identity()));

        for (CartLineModel line : cart.getLines()) {
            OrderLineEntity entity = existing.get(line.getProductId());
            if (entity == null) {
                entity = new OrderLineEntity();
                entity.setOrder(order);
                entity.setProductId(line.getProductId());
                entity.setPaymentMode(PaymentMode.WALLET);
                order.getLines().add(entity);
            }
            entity.setProductName(line.getProductName());
            entity.setQuantity(line.getQuantity());
            entity.setUnitPrice(line.getUnitPrice());
            entity.setUnitPoints(line.getUnitPoints());
        }

        return cartOutMapper.toModel(orderRepository.saveAndFlush(order));
    }

    @Override
    public void deleteByClientId(UUID clientId) {
        findEntity(clientId).ifPresent(order -> {
            orderRepository.delete(order);
            orderRepository.flush();
        });
    }

    @Override
    public UUID markAsPaid(UUID clientId, PaymentMode paymentMode, BigDecimal totalPrice, String qrToken, String pickupCode) {
        OrderEntity order = findEntity(clientId).orElseThrow(CartException::emptyCart);
        order.setStatus(orderStatusRepository.findByName(OrderStatus.PAID.name()));
        order.setTotalPrice(totalPrice);
        order.setQrToken(qrToken);
        order.setPickupCode(pickupCode);
        order.getLines().forEach(line -> line.setPaymentMode(paymentMode));
        return orderRepository.saveAndFlush(order).getOrderId();
    }

    private Optional<OrderEntity> findEntity(UUID clientId) {
        return orderRepository.findByClientIdAndStatus_Name(clientId, OrderStatus.CART.name());
    }

    private OrderEntity newCart(UUID clientId) {
        OrderEntity order = new OrderEntity();
        order.setClientId(clientId);
        order.setStatus(orderStatusRepository.findByName(OrderStatus.CART.name()));
        return order;
    }
}
