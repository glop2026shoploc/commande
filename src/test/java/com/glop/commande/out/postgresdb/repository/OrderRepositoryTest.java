package com.glop.commande.out.postgresdb.repository;

import com.glop.commande.TestcontainersConfiguration;
import com.glop.commande.domain.model.PaymentMode;
import com.glop.commande.out.postgresdb.entity.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(TestcontainersConfiguration.class)
// Locations forcées : sans ça, un profil "local" actif (.env) chargerait aussi db/testdata
@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.locations=classpath:db/migration"
})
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
    @Autowired
    private EntityManager entityManager;

    @Test
    void testFindByClientIdShouldReturnOnlyClientOrdersMostRecentFirstWithLines() {
        UUID clientId = UUID.randomUUID();
        OrderEntity olderOrder = saveOrder(clientId, "COLLECTED", "qr-older");
        OrderEntity recentOrder = saveOrder(clientId, "READY", "qr-recent");
        saveOrder(UUID.randomUUID(), "READY", "qr-other-client");
        saveLine(recentOrder, "Croissant", 2);
        saveLine(recentOrder, "Baguette", 1);
        setCreatedAt(olderOrder, OffsetDateTime.now().minusDays(3));
        setCreatedAt(recentOrder, OffsetDateTime.now().minusHours(1));
        entityManager.clear();

        List<OrderEntity> result = orderRepository.findByClientIdOrderByCreatedAtDesc(clientId);

        assertThat(result).extracting(OrderEntity::getQrToken).containsExactly("qr-recent", "qr-older");
        assertThat(result.getFirst().getStatus().getName()).isEqualTo("READY");
        assertThat(result.getFirst().getLines()).extracting(OrderLineEntity::getProductName)
                .containsExactlyInAnyOrder("Croissant", "Baguette");
        assertThat(result.getLast().getLines()).isEmpty();
    }

    @Test
    void testFindByOrderIdAndClientIdShouldReturnOrderOnlyForItsClient() {
        UUID clientId = UUID.randomUUID();
        OrderEntity order = saveOrder(clientId, "READY", "qr-order");
        saveLine(order, "Croissant", 2);
        entityManager.clear();

        OrderEntity result = orderRepository.findByOrderIdAndClientId(order.getOrderId(), clientId);

        assertThat(result.getStatus().getName()).isEqualTo("READY");
        assertThat(result.getLines()).extracting(OrderLineEntity::getProductName).containsExactly("Croissant");
        assertThat(orderRepository.findByOrderIdAndClientId(order.getOrderId(), UUID.randomUUID())).isNull();
    }

    private OrderEntity saveOrder(UUID clientId, String status, String qrToken) {
        OrderEntity order = new OrderEntity();
        order.setClientId(clientId);
        order.setShopId(UUID.randomUUID());
        order.setStatus(orderStatusRepository.findByName(status));
        order.setTotalPrice(new BigDecimal("4.50"));
        order.setQrToken(qrToken);
        order.setPickupCode("1234");
        return orderRepository.saveAndFlush(order);
    }

    private void saveLine(OrderEntity order, String productName, int quantity) {
        OrderLineEntity line = new OrderLineEntity();
        line.setOrder(order);
        line.setProductId(UUID.randomUUID());
        line.setProductName(productName);
        line.setQuantity(quantity);
        line.setPaymentMode(PaymentMode.WALLET);
        line.setUnitPrice(new BigDecimal("1.50"));
        orderLineRepository.saveAndFlush(line);
    }

    /** created_at est rempli par Hibernate à l'insertion : on le force pour maîtriser l'ordre. */
    private void setCreatedAt(OrderEntity order, OffsetDateTime createdAt) {
        entityManager.createNativeQuery("UPDATE orders SET created_at = :createdAt WHERE order_id = :orderId")
                .setParameter("createdAt", createdAt)
                .setParameter("orderId", order.getOrderId())
                .executeUpdate();
    }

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
        line.setPaymentMode(PaymentMode.WALLET);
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
