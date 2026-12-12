package com.glop.commande.out.catalogue.adapter;

import com.glop.commande.domain.exception.CartException;
import com.glop.commande.domain.model.CatalogueProductModel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CatalogueProductAdapterOutTest {

    private static final String CATALOGUE_URL = "http://catalogue/api/catalogue";
    private static final UUID SHOP = UUID.randomUUID();
    private static final UUID CROISSANT = UUID.randomUUID();

    private MockRestServiceServer server;
    private CatalogueProductAdapterOut adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        adapter = new CatalogueProductAdapterOut(builder, CATALOGUE_URL);
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("julie", "jwt-du-client", List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testGetShopProductsMapsTheCatalogueResponseAndRelaysTheClientToken() {
        server.expect(requestTo(CATALOGUE_URL + "/shops/" + SHOP + "/products"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer jwt-du-client"))
                .andRespond(withSuccess("""
                        [{"productId":"%s","name":"Croissant","quantity":10,"price":1.20,"pointsPrice":12,"earnedPoints":1}]
                        """.formatted(CROISSANT), MediaType.APPLICATION_JSON));

        List<CatalogueProductModel> products = adapter.getShopProducts(SHOP);

        assertThat(products).containsExactly(
                new CatalogueProductModel(CROISSANT, "Croissant", new BigDecimal("1.20"), 12, 10));
        server.verify();
    }

    @Test
    void testGetShopProductsIsEmptyWhenTheShopIsUnknown() {
        server.expect(requestTo(CATALOGUE_URL + "/shops/" + SHOP + "/products"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(adapter.getShopProducts(SHOP)).isEmpty();
    }

    @Test
    void testGetShopProductsIsEmptyWhenTheResponseIsEmpty() {
        server.expect(requestTo(CATALOGUE_URL + "/shops/" + SHOP + "/products"))
                .andRespond(withSuccess());

        assertThat(adapter.getShopProducts(SHOP)).isEmpty();
    }

    @Test
    void testGetShopProductsFailsWhenTheCatalogueIsDown() {
        server.expect(requestTo(CATALOGUE_URL + "/shops/" + SHOP + "/products"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> adapter.getShopProducts(SHOP))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "CATALOGUE_UNAVAILABLE")
                .hasMessage("Impossible de vérifier la disponibilité des articles pour le moment.");
    }

    @Test
    void testRequestWithoutAuthenticatedUserIsSentWithoutToken() {
        SecurityContextHolder.clearContext();
        server.expect(requestTo(CATALOGUE_URL + "/shops/" + SHOP + "/products"))
                .andExpect(headerDoesNotExist(HttpHeaders.AUTHORIZATION))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertThat(adapter.getShopProducts(SHOP)).isEmpty();
        server.verify();
    }
}
