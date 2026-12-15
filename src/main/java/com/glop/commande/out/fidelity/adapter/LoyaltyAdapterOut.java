package com.glop.commande.out.fidelity.adapter;

import com.glop.commande.domain.exception.CartException;
import com.glop.commande.domain.port.out.LoyaltyPortOut;
import com.glop.commande.out.fidelity.payload.PointsBalanceResponse;
import com.glop.commande.out.fidelity.payload.PointsOperationRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;
import java.util.UUID;

/**
 * Points de fidélité via l'API REST du service fidelity.
 * Le JWT du client est relayé, comme pour le catalogue.
 */
@Component
public class LoyaltyAdapterOut implements LoyaltyPortOut {

    private final RestClient restClient;

    public LoyaltyAdapterOut(RestClient.Builder builder, @Value("${app.fidelity-url}") String fidelityUrl) {
        this.restClient = builder.clone().baseUrl(fidelityUrl).build();
    }

    @Override
    public int getPointsBalance(UUID clientId) {
        try {
            PointsBalanceResponse response = restClient.get()
                    .uri("/clients/{clientId}/points", clientId)
                    .headers(headers -> currentToken().ifPresent(headers::setBearerAuth))
                    .retrieve()
                    .body(PointsBalanceResponse.class);
            return response == null || response.pointsBalance() == null ? 0 : response.pointsBalance();
        } catch (HttpClientErrorException.NotFound e) {
            // Pas encore de compte fidélité : aucun point
            return 0;
        } catch (RestClientException e) {
            throw CartException.fidelityUnavailable();
        }
    }

    @Override
    public void spendPoints(UUID clientId, UUID shopId, UUID orderId, int points) {
        try {
            post("/clients/{clientId}/points/spend", clientId, new PointsOperationRequest(shopId, orderId, points));
        } catch (HttpClientErrorException.Conflict e) {
            throw CartException.pointsRefused();
        } catch (RestClientException e) {
            throw CartException.fidelityUnavailable();
        }
    }

    @Override
    public void earnPoints(UUID clientId, UUID shopId, UUID orderId, int points) {
        try {
            post("/clients/{clientId}/points/earn", clientId, new PointsOperationRequest(shopId, orderId, points));
        } catch (RestClientException e) {
            throw CartException.fidelityUnavailable();
        }
    }

    private void post(String uri, UUID clientId, PointsOperationRequest body) {
        restClient.post()
                .uri(uri, clientId)
                .headers(headers -> currentToken().ifPresent(headers::setBearerAuth))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    private static Optional<String> currentToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getCredentials() instanceof String token) {
            return Optional.of(token);
        }
        return Optional.empty();
    }
}
