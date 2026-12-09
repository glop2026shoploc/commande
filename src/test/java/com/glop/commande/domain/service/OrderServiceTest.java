package com.glop.commande.domain.service;

import com.glop.commande.domain.model.OrderModel;
import com.glop.commande.domain.model.OrderStatus;
import com.glop.commande.domain.port.out.OrderPortOut;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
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
}
