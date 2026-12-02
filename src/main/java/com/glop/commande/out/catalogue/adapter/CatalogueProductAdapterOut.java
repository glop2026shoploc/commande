package com.glop.commande.out.catalogue.adapter;

import com.glop.commande.domain.exception.CartException;
import com.glop.commande.domain.model.CatalogueProductModel;
import com.glop.commande.domain.port.out.CatalogueProductPort;
import com.glop.commande.out.catalogue.payload.CatalogueProductResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * lire les produits via l'API REST du service catalogue.
 * Le JWT du client est relayé : le catalogue exige un utilisateur authentifié.
 */
@Component
public class CatalogueProductAdapterOut implements CatalogueProductPort {

    private static final ParameterizedTypeReference<List<CatalogueProductResponse>> PRODUCT_LIST =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    public CatalogueProductAdapterOut(RestClient.Builder builder, @Value("${app.catalogue-url}") String catalogueUrl) {
        this.restClient = builder.clone().baseUrl(catalogueUrl).build();
    }

    @Override
    public List<CatalogueProductModel> getShopProducts(UUID shopId) {
        List<CatalogueProductResponse> products;
        try {
            products = restClient.get()
                    .uri("/shops/{shopId}/products", shopId)
                    .headers(headers -> currentToken().ifPresent(headers::setBearerAuth))
                    .retrieve()
                    .body(PRODUCT_LIST);
        } catch (HttpClientErrorException.NotFound e) {
            // Commerce inconnu : aucun produit à proposer
            return List.of();
        } catch (RestClientException e) {
            throw CartException.catalogueUnavailable();
        }
        if (products == null) {
            return List.of();
        }
        return products.stream()
                .map(p -> new CatalogueProductModel(p.productId(), p.name(), p.price(), p.pointsPrice(), p.quantity()))
                .toList();
    }

    private static Optional<String> currentToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getCredentials() instanceof String token) {
            return Optional.of(token);
        }
        return Optional.empty();
    }
}
