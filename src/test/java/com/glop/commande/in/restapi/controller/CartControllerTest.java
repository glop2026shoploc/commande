package com.glop.commande.in.restapi.controller;

import com.glop.commande.TestcontainersConfiguration;
import com.glop.commande.domain.model.CatalogueProductModel;
import com.glop.commande.domain.model.PaymentMode;
import com.glop.commande.domain.port.out.CatalogueProductPort;
import com.glop.commande.domain.port.out.LoyaltyPortOut;
import com.glop.commande.out.postgresdb.entity.OrderEntity;
import com.glop.commande.out.postgresdb.entity.OrderLineEntity;
import com.glop.commande.out.postgresdb.entity.WalletEntity;
import com.glop.commande.out.postgresdb.repository.OrderLineRepository;
import com.glop.commande.out.postgresdb.repository.OrderRepository;
import com.glop.commande.out.postgresdb.repository.WalletRepository;
import io.jsonwebtoken.Jwts;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class CartControllerTest {

    private static final UUID SHOP = UUID.randomUUID();
    private static final UUID OTHER_SHOP = UUID.randomUUID();
    private static final UUID CROISSANT = UUID.randomUUID();
    private static final UUID BAGUETTE = UUID.randomUUID();
    private static final UUID CAFE = UUID.randomUUID();

    @LocalServerPort
    int port;

    @Autowired
    private SecretKey jwtKey;
    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private OrderLineRepository orderLineRepository;
    @Autowired
    private WalletRepository walletRepository;

    @MockitoBean
    private CatalogueProductPort catalogueProductPort;
    @MockitoBean
    private LoyaltyPortOut loyaltyPortOut;

    private final UUID clientId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        RestAssured.basePath = "/api/commande";
        when(catalogueProductPort.getShopProducts(eq(SHOP))).thenReturn(List.of(
                new CatalogueProductModel(CROISSANT, "Croissant", new BigDecimal("1.20"), 12, 10),
                new CatalogueProductModel(BAGUETTE, "Baguette", new BigDecimal("1.10"), null, 0)));
        when(catalogueProductPort.getShopProducts(eq(OTHER_SHOP))).thenReturn(List.of(
                new CatalogueProductModel(CAFE, "Café", new BigDecimal("2.50"), null, 5)));
    }

    @AfterEach
    void cleanUp() {
        orderRepository.deleteAll();
        walletRepository.deleteAll();
    }

    @Test
    void testCartRequiresAClientToken() {
        given().when().get("/cart").then().statusCode(401);

        given().header(HttpHeaders.AUTHORIZATION, "Bearer " + token("MERCHANT", null))
                .when().get("/cart").then().statusCode(403);
    }

    @Test
    void testEmptyCartWhenNothingAdded() {
        asClient().when().get("/cart").then()
                .statusCode(200)
                .body("items", empty())
                .body("total", equalTo(0))
                .body("status", equalTo("CART"));
    }

    @Test
    void testAddedItemsArePersistedAndFoundAgain() {
        addItem(SHOP, CROISSANT, 2).then()
                .statusCode(200)
                .body("shopId", equalTo(SHOP.toString()))
                .body("items[0].name", equalTo("Croissant"))
                .body("items[0].quantity", equalTo(2))
                .body("total", equalTo(2.40f));

        // Nouvelle visite : le panier est relu en base
        asClient().when().get("/cart").then()
                .statusCode(200)
                .body("itemCount", equalTo(2))
                .body("total", equalTo(2.40f))
                .body("hasUnavailableItems", equalTo(false));

        assertThat(orderRepository.findByClientIdAndStatus_Name(clientId, "CART")).hasValueSatisfying(order ->
                assertThat(order.getTotalPrice()).isEqualByComparingTo("2.40"));
    }

    @Test
    void testCannotAddUnavailableItem() {
        addItem(SHOP, BAGUETTE, 1).then()
                .statusCode(409)
                .body("code", equalTo("PRODUCT_UNAVAILABLE"));
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void testCannotMixShops() {
        addItem(SHOP, CROISSANT, 1).then().statusCode(200);

        addItem(OTHER_SHOP, CAFE, 1).then()
                .statusCode(409)
                .body("code", equalTo("CART_OTHER_SHOP"));
    }

    @Test
    void testNotifiesWhenItemBecameUnavailable() {
        addItem(SHOP, CROISSANT, 3).then().statusCode(200);
        when(catalogueProductPort.getShopProducts(eq(SHOP))).thenReturn(List.of(
                new CatalogueProductModel(CROISSANT, "Croissant", new BigDecimal("1.20"), 12, 0)));

        asClient().when().get("/cart").then()
                .statusCode(200)
                .body("hasUnavailableItems", equalTo(true))
                .body("items[0].available", equalTo(false))
                .body("total", equalTo(0));
    }

    @Test
    void testUpdateAndRemoveItems() {
        addItem(SHOP, CROISSANT, 1).then().statusCode(200);

        asClient().contentType(ContentType.JSON).body(Map.of("quantity", 4))
                .when().put("/cart/items/" + CROISSANT).then()
                .statusCode(200)
                .body("items[0].quantity", equalTo(4))
                .body("total", equalTo(4.80f));

        asClient().when().delete("/cart/items/" + CROISSANT).then()
                .statusCode(200)
                .body("items", empty())
                .body("total", equalTo(0));

        assertThat(orderRepository.count()).isZero();
        assertThat(orderLineRepository.count()).isZero();
    }

    @Test
    void testClientTokenWithoutClientIdIsForbidden() {
        given().header(HttpHeaders.AUTHORIZATION, "Bearer " + token("CLIENT", null))
                .when().get("/cart").then().statusCode(403);
    }

    @Test
    void testAddItemRequiresShopAndProduct() {
        asClient().contentType(ContentType.JSON).body(Map.of("productId", CROISSANT, "quantity", 1))
                .when().post("/cart/items").then()
                .statusCode(400)
                .body("code", equalTo("INVALID_REQUEST"))
                .body("message", equalTo("Le commerçant et le produit sont obligatoires."));

        asClient().contentType(ContentType.JSON).body(Map.of("shopId", SHOP, "quantity", 1))
                .when().post("/cart/items").then()
                .statusCode(400);
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void testAddItemWithoutQuantityAddsOne() {
        asClient().contentType(ContentType.JSON).body(Map.of("shopId", SHOP, "productId", CROISSANT))
                .when().post("/cart/items").then()
                .statusCode(200)
                .body("items[0].quantity", equalTo(1))
                .body("total", equalTo(1.20f));
    }

    @Test
    void testUpdateItemRequiresAQuantity() {
        addItem(SHOP, CROISSANT, 1).then().statusCode(200);

        asClient().contentType(ContentType.JSON).body(Map.of())
                .when().put("/cart/items/" + CROISSANT).then()
                .statusCode(400)
                .body("code", equalTo("INVALID_REQUEST"))
                .body("message", equalTo("La quantité est obligatoire."));
    }

    @Test
    void testRemovingOneItemKeepsTheOthersInDatabase() {
        UUID chocolatine = UUID.randomUUID();
        when(catalogueProductPort.getShopProducts(eq(SHOP))).thenReturn(List.of(
                new CatalogueProductModel(CROISSANT, "Croissant", new BigDecimal("1.20"), 12, 10),
                new CatalogueProductModel(chocolatine, "Chocolatine", new BigDecimal("1.40"), 14, 10)));
        addItem(SHOP, CROISSANT, 2).then().statusCode(200);
        addItem(SHOP, chocolatine, 1).then().statusCode(200);

        asClient().when().delete("/cart/items/" + chocolatine).then()
                .statusCode(200)
                .body("items.productId", contains(CROISSANT.toString()))
                .body("total", equalTo(2.40f));

        assertThat(orderLineRepository.findAll()).extracting(OrderLineEntity::getProductId).containsExactly(CROISSANT);
    }

    @Test
    void testUnreadableBodyIsRejected() {
        addItem(SHOP, CROISSANT, 1).then().statusCode(200);

        // "CB" n'est plus un moyen de paiement : le corps ne peut pas être lu
        checkout("CB").then()
                .statusCode(400)
                .body("code", equalTo("INVALID_REQUEST"))
                .body("message", equalTo("Requête invalide."));
    }

    @Test
    void testClearCart() {
        addItem(SHOP, CROISSANT, 1).then().statusCode(200);

        asClient().when().delete("/cart").then().statusCode(204);

        assertThat(orderRepository.count()).isZero();
        addItem(OTHER_SHOP, CAFE, 1).then().statusCode(200);
    }

    private io.restassured.response.Response addItem(UUID shopId, UUID productId, int quantity) {
        return asClient().contentType(ContentType.JSON)
                .body(Map.of("shopId", shopId, "productId", productId, "quantity", quantity))
                .when().post("/cart/items");
    }

    private io.restassured.specification.RequestSpecification asClient() {
        return given().header(HttpHeaders.AUTHORIZATION, "Bearer " + token("CLIENT", clientId));
    }

    private String token(String role, UUID client) {
        var builder = Jwts.builder().subject("julie@test.fr").claim("role", role);
        if (client != null) {
            builder.claim("clientId", client.toString());
        }
        return builder.signWith(jwtKey).compact();
    }

    @Test
    void testCheckoutWithWalletCreatesPaidOrderDebitsWalletAndEarnsPoints() {
        giveWallet("10.00");
        addItem(SHOP, CROISSANT, 2).then().statusCode(200);

        String orderId = checkout("WALLET").then()
                .statusCode(201)
                .body("orderId", notNullValue())
                .extract().path("orderId");

        OrderEntity order = orderRepository.findByClientIdOrderByCreatedAtDesc(clientId).getFirst();
        assertThat(order.getOrderId()).hasToString(orderId);
        assertThat(order.getStatus().getName()).isEqualTo("PAID");
        assertThat(order.getTotalPrice()).isEqualByComparingTo("2.40");
        assertThat(order.getPickupCode()).matches("\\d{6}");
        assertThat(order.getQrToken()).isNotBlank();
        assertThat(order.getLines()).extracting(OrderLineEntity::getPaymentMode).containsOnly(PaymentMode.WALLET);
        assertThat(walletRepository.findByClientId(clientId).getBalance()).isEqualByComparingTo("7.60");
        verify(loyaltyPortOut).earnPoints(clientId, SHOP, UUID.fromString(orderId), 2);
        // La commande payée n'est plus le panier
        asClient().when().get("/cart").then().statusCode(200).body("items", empty());
    }

    @Test
    void testCheckoutWithPointsSpendsPointsAndEarnsNone() {
        when(loyaltyPortOut.getPointsBalance(clientId)).thenReturn(100);
        addItem(SHOP, CROISSANT, 2).then().statusCode(200);

        String orderId = checkout("POINTS").then().statusCode(201).extract().path("orderId");

        OrderEntity order = orderRepository.findByClientIdOrderByCreatedAtDesc(clientId).getFirst();
        assertThat(order.getTotalPrice()).isEqualByComparingTo("0");
        assertThat(order.getLines()).extracting(OrderLineEntity::getPaymentMode).containsOnly(PaymentMode.POINTS);
        verify(loyaltyPortOut).spendPoints(clientId, SHOP, UUID.fromString(orderId), 24);
        verify(loyaltyPortOut, never()).earnPoints(any(), any(), any(), anyInt());
    }

    @Test
    void testCheckoutWithPointsIsRefusedWhenBalanceIsTooLow() {
        when(loyaltyPortOut.getPointsBalance(clientId)).thenReturn(10);
        addItem(SHOP, CROISSANT, 2).then().statusCode(200);

        checkout("POINTS").then()
                .statusCode(409)
                .body("code", equalTo("NOT_ENOUGH_POINTS"));

        // Le panier est intact
        asClient().when().get("/cart").then().statusCode(200).body("items", hasSize(1));
        verify(loyaltyPortOut, never()).spendPoints(any(), any(), any(), anyInt());
    }

    @Test
    void testCheckoutWithWalletIsRefusedWhenBalanceIsTooLow() {
        giveWallet("1.00");
        addItem(SHOP, CROISSANT, 2).then().statusCode(200);

        checkout("WALLET").then()
                .statusCode(409)
                .body("code", equalTo("NOT_ENOUGH_WALLET"));

        assertThat(walletRepository.findByClientId(clientId).getBalance()).isEqualByComparingTo("1.00");
    }

    @Test
    void testCheckoutRequiresAPaymentMode() {
        addItem(SHOP, CROISSANT, 1).then().statusCode(200);

        asClient().contentType(ContentType.JSON).body(Map.of()).when().post("/cart/checkout").then()
                .statusCode(400)
                .body("code", equalTo("INVALID_REQUEST"));
    }

    private io.restassured.response.Response checkout(String paymentMode) {
        return asClient().contentType(ContentType.JSON)
                .body(Map.of("paymentMode", paymentMode))
                .when().post("/cart/checkout");
    }

    private void giveWallet(String balance) {
        WalletEntity wallet = new WalletEntity();
        wallet.setClientId(clientId);
        wallet.setBalance(new BigDecimal(balance));
        walletRepository.save(wallet);
    }
}
