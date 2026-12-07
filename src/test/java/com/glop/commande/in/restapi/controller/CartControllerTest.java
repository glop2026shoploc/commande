package com.glop.commande.in.restapi.controller;

import com.glop.commande.TestcontainersConfiguration;
import com.glop.commande.domain.model.CatalogueProductModel;
import com.glop.commande.domain.port.out.CatalogueProductPort;
import com.glop.commande.out.postgresdb.repository.OrderLineRepository;
import com.glop.commande.out.postgresdb.repository.OrderRepository;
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
import static org.mockito.ArgumentMatchers.eq;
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

    @MockitoBean
    private CatalogueProductPort catalogueProductPort;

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
    }

    @Test
    void cartRequiresAClientToken() {
        given().when().get("/cart").then().statusCode(401);

        given().header(HttpHeaders.AUTHORIZATION, "Bearer " + token("MERCHANT", null))
                .when().get("/cart").then().statusCode(403);
    }

    @Test
    void emptyCartWhenNothingAdded() {
        asClient().when().get("/cart").then()
                .statusCode(200)
                .body("items", empty())
                .body("total", equalTo(0))
                .body("status", equalTo("CART"));
    }

    @Test
    void addedItemsArePersistedAndFoundAgain() {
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
    void cannotAddUnavailableItem() {
        addItem(SHOP, BAGUETTE, 1).then()
                .statusCode(409)
                .body("code", equalTo("PRODUCT_UNAVAILABLE"));
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void cannotMixShops() {
        addItem(SHOP, CROISSANT, 1).then().statusCode(200);

        addItem(OTHER_SHOP, CAFE, 1).then()
                .statusCode(409)
                .body("code", equalTo("CART_OTHER_SHOP"));
    }

    @Test
    void notifiesWhenItemBecameUnavailable() {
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
    void updateAndRemoveItems() {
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
    void clearCart() {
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
}
