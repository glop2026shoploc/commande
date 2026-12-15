package com.glop.commande.in.restapi.controller;

import com.glop.commande.TestcontainersConfiguration;
import com.glop.commande.domain.service.CommandeCatalogueService;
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
import java.util.UUID;

import static io.restassured.RestAssured.given;

@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class CommandeSecurityTest {

    @LocalServerPort
    int port;

    @Autowired
    private SecretKey jwtKey;

    @MockitoBean
    private CommandeCatalogueService commandeCatalogueService;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
        RestAssured.basePath = "/api/commande";
    }

    @Test
    void testRequestWithoutTokenIsRejected() {
        given()
        .when()
                .get("/commandes/test-catalogue")
        .then()
                .statusCode(401);
    }

    @Test
    void testRequestWithValidTokenIsAccepted() {
        String token = Jwts.builder()
                .subject("client@test.fr")
                .claim("role", "CLIENT")
                .claim("clientId", UUID.randomUUID().toString())
                .signWith(jwtKey)
                .compact();

        given()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
        .when()
                .get("/commandes/test-catalogue")
        .then()
                .statusCode(200);
    }
}
