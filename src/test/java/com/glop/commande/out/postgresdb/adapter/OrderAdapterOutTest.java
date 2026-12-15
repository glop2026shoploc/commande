package com.glop.commande.out.postgresdb.adapter;

import com.glop.commande.domain.model.OrderLineModel;
import com.glop.commande.domain.model.OrderModel;
import com.glop.commande.domain.model.OrderStatus;
import com.glop.commande.domain.model.PaymentMode;
import com.glop.commande.out.postgresdb.entity.OrderEntity;
import com.glop.commande.out.postgresdb.entity.OrderLineEntity;
import com.glop.commande.out.postgresdb.entity.OrderStatusEntity;
import com.glop.commande.out.postgresdb.mapper.OrderOutMapperImpl;
import com.glop.commande.out.postgresdb.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderAdapterOutTest {
    @Mock
    private OrderRepository orderRepository;

    @Test
    void testFindByClientIdShouldMapOrdersWithStatusAndLines() {
        UUID clientId = UUID.randomUUID();
        UUID shopId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID orderLineId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-12-01T10:00:00Z");
        OffsetDateTime readyAt = OffsetDateTime.parse("2026-12-01T11:00:00Z");
        OffsetDateTime pickupDeadline = OffsetDateTime.parse("2026-12-03T11:00:00Z");

        OrderStatusEntity status = new OrderStatusEntity();
        status.setName("READY");
        OrderEntity order = new OrderEntity();
        order.setOrderId(orderId);
        order.setClientId(clientId);
        order.setShopId(shopId);
        order.setStatus(status);
        order.setCreatedAt(createdAt);
        order.setReadyAt(readyAt);
        order.setPickupDeadline(pickupDeadline);
        order.setTotalPrice(new BigDecimal("9.60"));
        order.setPickupCode("562917");
        OrderLineEntity line = new OrderLineEntity();
        line.setOrderLineId(orderLineId);
        line.setOrder(order);
        line.setProductId(productId);
        line.setProductName("Croissant pur beurre");
        line.setQuantity(6);
        line.setPaymentMode(PaymentMode.WALLET);
        line.setUnitPrice(new BigDecimal("1.60"));
        order.setLines(List.of(line));
        when(orderRepository.findByClientIdOrderByCreatedAtDesc(clientId)).thenReturn(List.of(order));
        OrderAdapterOut adapter = new OrderAdapterOut(orderRepository, new OrderOutMapperImpl());

        List<OrderModel> result = adapter.findByClientId(clientId);

        assertThat(result).containsExactly(new OrderModel(orderId, clientId, shopId, OrderStatus.READY,
                createdAt, readyAt, pickupDeadline, null, new BigDecimal("9.60"), "562917",
                List.of(new OrderLineModel(orderLineId, productId, "Croissant pur beurre", 6, PaymentMode.WALLET,
                        new BigDecimal("1.60"), null))));
    }
}
