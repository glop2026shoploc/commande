package com.glop.commande.out.postgresdb.repository;

import com.glop.commande.TestcontainersConfiguration;
import com.glop.commande.domain.model.PaymentMode;
import com.glop.commande.out.postgresdb.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(TestcontainersConfiguration.class)
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
class OrderRepositoryTest {

    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private OrderStatusRepository orderStatusRepository;
    @Autowired
    private OrderLineRepository orderLineRepository;
    @Autowired
    private TransactionRepository transactionRepository;
    @Autowired
    private TransactionTypeRepository transactionTypeRepository;
    @Autowired
    private WalletRepository walletRepository;

    @Test
    void testSaveOrderWithLineAndTransaction() {
        OrderEntity order = new OrderEntity();
        order.setClientId(UUID.randomUUID());
        order.setShopId(UUID.randomUUID());
        order.setStatus(orderStatusRepository.findByName("IN_PROGRESS"));
        order.setTotalPrice(new BigDecimal("4.50"));
        order.setQrToken("qr-token");
        order.setPickupCode("1234");
        orderRepository.saveAndFlush(order);

        OrderLineEntity line = new OrderLineEntity();
        line.setOrder(order);
        line.setProductId(UUID.randomUUID());
        line.setProductName("Baguette");
        line.setQuantity(3);
        line.setPaymentMode(PaymentMode.CB);
        line.setUnitPrice(new BigDecimal("1.50"));
        orderLineRepository.saveAndFlush(line);

        TransactionEntity transaction = new TransactionEntity();
        transaction.setTransactionType(transactionTypeRepository.findByName("MONEY"));
        transaction.setOrder(order);
        transaction.setClientId(order.getClientId());
        transaction.setShopId(order.getShopId());
        transaction.setAmount(new BigDecimal("4.50"));
        transactionRepository.saveAndFlush(transaction);

        assertThat(order.getCreatedAt()).isNotNull();
        assertThat(orderLineRepository.count()).isEqualTo(1);
        assertThat(transactionRepository.count()).isEqualTo(1);
    }

    @Test
    void testWalletBalanceShouldNotExceed200() {
        WalletEntity wallet = new WalletEntity();
        wallet.setClientId(UUID.randomUUID());
        wallet.setBalance(new BigDecimal("250.00"));

        assertThatThrownBy(() -> walletRepository.saveAndFlush(wallet))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
