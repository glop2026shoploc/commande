package com.glop.commande.out.fidelity.adapter;

import com.glop.commande.domain.exception.CartException;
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

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class LoyaltyAdapterOutTest {

    private static final String FIDELITY_URL = "http://fidelity/api/fidelity";
    private static final UUID CLIENT = UUID.randomUUID();
    private static final UUID SHOP = UUID.randomUUID();
    private static final UUID ORDER = UUID.randomUUID();

    private MockRestServiceServer server;
    private LoyaltyAdapterOut adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        adapter = new LoyaltyAdapterOut(builder, FIDELITY_URL);
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("julie", "jwt-du-client", List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testGetPointsBalanceReturnsTheBalanceAndRelaysTheClientToken() {
        server.expect(requestTo(FIDELITY_URL + "/clients/" + CLIENT + "/points"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer jwt-du-client"))
                .andRespond(withSuccess("{\"pointsBalance\":150}", MediaType.APPLICATION_JSON));

        assertThat(adapter.getPointsBalance(CLIENT)).isEqualTo(150);
        server.verify();
    }

    @Test
    void testGetPointsBalanceIsZeroWhenTheClientHasNoLoyaltyAccount() {
        server.expect(requestTo(FIDELITY_URL + "/clients/" + CLIENT + "/points"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(adapter.getPointsBalance(CLIENT)).isZero();
    }

    @Test
    void testGetPointsBalanceIsZeroWhenTheBalanceIsMissing() {
        server.expect(requestTo(FIDELITY_URL + "/clients/" + CLIENT + "/points"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThat(adapter.getPointsBalance(CLIENT)).isZero();
    }

    @Test
    void testGetPointsBalanceIsZeroWhenTheResponseIsEmpty() {
        server.expect(requestTo(FIDELITY_URL + "/clients/" + CLIENT + "/points"))
                .andRespond(withSuccess());

        assertThat(adapter.getPointsBalance(CLIENT)).isZero();
    }

    @Test
    void testGetPointsBalanceFailsWhenFidelityIsDown() {
        server.expect(requestTo(FIDELITY_URL + "/clients/" + CLIENT + "/points"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> adapter.getPointsBalance(CLIENT))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "FIDELITY_UNAVAILABLE");
    }

    @Test
    void testRequestWithoutAuthenticatedUserIsSentWithoutToken() {
        SecurityContextHolder.clearContext();
        server.expect(requestTo(FIDELITY_URL + "/clients/" + CLIENT + "/points"))
                .andExpect(headerDoesNotExist(HttpHeaders.AUTHORIZATION))
                .andRespond(withSuccess("{\"pointsBalance\":10}", MediaType.APPLICATION_JSON));

        assertThat(adapter.getPointsBalance(CLIENT)).isEqualTo(10);
        server.verify();
    }

    @Test
    void testSpendPointsPostsTheOperation() {
        server.expect(requestTo(FIDELITY_URL + "/clients/" + CLIENT + "/points/spend"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer jwt-du-client"))
                .andExpect(content().json("{\"shopId\":\"" + SHOP + "\",\"orderId\":\"" + ORDER + "\",\"points\":36}"))
                .andRespond(withSuccess());

        adapter.spendPoints(CLIENT, SHOP, ORDER, 36);

        server.verify();
    }

    @Test
    void testSpendPointsIsRefusedWhenFidelityAnswersConflict() {
        server.expect(requestTo(FIDELITY_URL + "/clients/" + CLIENT + "/points/spend"))
                .andRespond(withStatus(HttpStatus.CONFLICT));

        assertThatThrownBy(() -> adapter.spendPoints(CLIENT, SHOP, ORDER, 36))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "NOT_ENOUGH_POINTS")
                .hasMessage("Votre solde de points ne suffit plus pour cette commande.");
    }

    @Test
    void testSpendPointsFailsWhenFidelityIsDown() {
        server.expect(requestTo(FIDELITY_URL + "/clients/" + CLIENT + "/points/spend"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> adapter.spendPoints(CLIENT, SHOP, ORDER, 36))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "FIDELITY_UNAVAILABLE");
    }

    @Test
    void testEarnPointsPostsTheOperation() {
        server.expect(requestTo(FIDELITY_URL + "/clients/" + CLIENT + "/points/earn"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"shopId\":\"" + SHOP + "\",\"orderId\":\"" + ORDER + "\",\"points\":3}"))
                .andRespond(withSuccess());

        adapter.earnPoints(CLIENT, SHOP, ORDER, 3);

        server.verify();
    }

    @Test
    void testEarnPointsFailsWhenFidelityIsDown() {
        server.expect(requestTo(FIDELITY_URL + "/clients/" + CLIENT + "/points/earn"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> adapter.earnPoints(CLIENT, SHOP, ORDER, 3))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "FIDELITY_UNAVAILABLE");
    }
}
