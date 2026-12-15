package com.glop.commande.domain.service;

import com.glop.commande.domain.model.OrderModel;
import com.glop.commande.domain.model.OrderStatus;
import com.glop.commande.domain.port.out.OrderPortOut;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock
    private OrderPortOut orderPortOut;
    @InjectMocks
    private OrderService orderService;

    @Test
    void testListClientOrdersShouldReturnOrdersFromPort() {
        UUID clientId = UUID.randomUUID();
        List<OrderModel> orders = List.of(OrderModel.builder()
                .orderId(UUID.randomUUID())
                .clientId(clientId)
                .status(OrderStatus.READY)
                .build());
        when(orderPortOut.findByClientId(clientId)).thenReturn(orders);

        assertThat(orderService.listClientOrders(clientId)).isEqualTo(orders);
    }

    @Test
    void testGetClientOrderShouldReturnOrderFromPort() {
        UUID clientId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        OrderModel order = OrderModel.builder().orderId(orderId).clientId(clientId).status(OrderStatus.READY).build();
        when(orderPortOut.findByIdAndClientId(orderId, clientId)).thenReturn(order);

        assertThat(orderService.getClientOrder(clientId, orderId)).isEqualTo(order);
    }

    @Test
    void testGetClientOrderShouldThrowNotFoundWhenOrderIsMissing() {
        UUID clientId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        when(orderPortOut.findByIdAndClientId(orderId, clientId)).thenReturn(null);

        assertThatThrownBy(() -> orderService.getClientOrder(clientId, orderId))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Commande introuvable.");
    }

    @Test
    void testGetClientOrderShouldThrowNotFoundWhenOrderIsACart() {
        UUID clientId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        OrderModel cart = OrderModel.builder().orderId(orderId).clientId(clientId).status(OrderStatus.CART).build();
        when(orderPortOut.findByIdAndClientId(orderId, clientId)).thenReturn(cart);

        assertThatThrownBy(() -> orderService.getClientOrder(clientId, orderId))
                .isInstanceOf(ResponseStatusException.class);
    }
}
