package com.glop.commande.in.restapi.controller;

import com.glop.commande.TestcontainersConfiguration;
import com.glop.commande.domain.model.OrderLineModel;
import com.glop.commande.domain.model.OrderModel;
import com.glop.commande.domain.model.OrderStatus;
import com.glop.commande.domain.model.PaymentMode;
import com.glop.commande.domain.port.in.OrderPortIn;
import io.jsonwebtoken.Jwts;
import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class OrderControllerTest {

    @LocalServerPort
    int port;

    @Autowired
    private SecretKey jwtKey;

    @MockitoBean
    private OrderPortIn orderPortIn;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        RestAssured.basePath = "/api/commande";
    }

    @Test
    void testListMyOrdersShouldReturnOrdersOfConnectedClient() {
        UUID clientId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID shopId = UUID.randomUUID();
        OrderModel order = OrderModel.builder()
                .orderId(orderId)
                .clientId(clientId)
                .shopId(shopId)
                .status(OrderStatus.READY)
                .createdAt(OffsetDateTime.parse("2026-12-01T10:00:00Z"))
                .readyAt(OffsetDateTime.parse("2026-12-01T11:00:00Z"))
                .pickupDeadline(OffsetDateTime.parse("2026-12-03T11:00:00Z"))
                .totalPrice(new BigDecimal("9.60"))
                .pickupCode("562917")
                .lines(List.of(OrderLineModel.builder()
                        .orderLineId(UUID.randomUUID())
                        .productId(UUID.randomUUID())
                        .productName("Croissant pur beurre")
                        .quantity(6)
                        .paymentMode(PaymentMode.CB)
                        .unitPrice(new BigDecimal("1.60"))
                        .build()))
                .build();
        when(orderPortIn.listClientOrders(clientId)).thenReturn(List.of(order));

        given()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("CLIENT", "clientId", clientId))
        .when()
                .get("/orders")
        .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].orderId", equalTo(orderId.toString()))
                .body("[0].shopId", equalTo(shopId.toString()))
                .body("[0].status", equalTo("READY"))
                .body("[0].createdAt", startsWith("2026-12-01T10:00"))
                .body("[0].pickupDeadline", startsWith("2026-12-03T11:00"))
                .body("[0].collectedAt", nullValue())
                .body("[0].totalPrice", equalTo(9.60f))
                .body("[0].pickupCode", equalTo("562917"))
                .body("[0].clientId", nullValue())
                .body("[0].lines[0].productName", equalTo("Croissant pur beurre"))
                .body("[0].lines[0].quantity", equalTo(6))
                .body("[0].lines[0].paymentMode", equalTo("CB"))
                .body("[0].lines[0].unitPoints", nullValue());
    }

    @Test
    void testListMyOrdersWithoutTokenShouldBeRejected() {
        given()
        .when()
                .get("/orders")
        .then()
                .statusCode(401);

        verifyNoInteractions(orderPortIn);
    }

    @Test
    void testListMyOrdersAsMerchantShouldBeForbidden() {
        given()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("MERCHANT", "shopId", UUID.randomUUID()))
        .when()
                .get("/orders")
        .then()
                .statusCode(403);

        verifyNoInteractions(orderPortIn);
    }

    private String token(String role, String idClaim, UUID id) {
        return Jwts.builder()
                .subject("user@test.fr")
                .claim("role", role)
                .claim(idClaim, id.toString())
                .signWith(jwtKey)
                .compact();
    }
}
