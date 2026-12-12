package com.glop.commande.in.restapi.controller;

import com.glop.commande.TestcontainersConfiguration;
import com.glop.commande.out.postgresdb.entity.WalletEntity;
import com.glop.commande.out.postgresdb.repository.WalletRepository;
import io.jsonwebtoken.Jwts;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class WalletControllerTest {

    @LocalServerPort
    int port;

    @Autowired
    private SecretKey jwtKey;

    @Autowired
    private WalletRepository walletRepository;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        RestAssured.basePath = "/api/commande";
    }

    @Test
    void testGetWalletNeedsAToken() {
        given()
        .when()
                .get("/wallet")
        .then()
                .statusCode(401);
    }

    @Test
    void testMerchantCannotGetAWallet() {
        given()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("MERCHANT", UUID.randomUUID()))
        .when()
                .get("/wallet")
        .then()
                .statusCode(403);
    }

    @Test
    void testClientWithoutWalletHasZeroBalance() {
        given()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("CLIENT", UUID.randomUUID()))
        .when()
                .get("/wallet")
        .then()
                .statusCode(200)
                .body("balance", equalTo(0));
    }

    @Test
    void testClientGetsTheBalanceOfHisWallet() {
        UUID clientId = UUID.randomUUID();
        WalletEntity wallet = new WalletEntity();
        wallet.setClientId(clientId);
        wallet.setBalance(new BigDecimal("42.50"));
        walletRepository.save(wallet);

        given()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("CLIENT", clientId))
        .when()
                .get("/wallet")
        .then()
                .statusCode(200)
                .body("balance", equalTo(42.5f));
    }

    @Test
    void testClientCanRechargeHisWallet() {
        UUID clientId = UUID.randomUUID();
        String token = token("CLIENT", clientId);

        given()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(ContentType.JSON)
                .body("{\"amount\": 20.50}")
        .when()
                .post("/wallet/recharge")
        .then()
                .statusCode(200)
                .body("balance", equalTo(20.5f));

        given()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
        .when()
                .get("/wallet")
        .then()
                .statusCode(200)
                .body("balance", equalTo(20.5f));
    }

    @Test
    void testRechargeOver200IsRefused() {
        given()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("CLIENT", UUID.randomUUID()))
                .contentType(ContentType.JSON)
                .body("{\"amount\": 250}")
        .when()
                .post("/wallet/recharge")
        .then()
                .statusCode(400);
    }

    @Test
    void testMerchantCannotRechargeAWallet() {
        given()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("MERCHANT", UUID.randomUUID()))
                .contentType(ContentType.JSON)
                .body("{\"amount\": 20}")
        .when()
                .post("/wallet/recharge")
        .then()
                .statusCode(403);
    }

    private String token(String role, UUID clientId) {
        return Jwts.builder()
                .subject("client@test.fr")
                .claim("role", role)
                .claim("clientId", clientId.toString())
                .signWith(jwtKey)
                .compact();
    }
}
