package com.glop.commande.domain.port.out;

import com.glop.commande.domain.model.CartModel;

import java.util.Optional;
import java.util.UUID;

public interface CartPortOut {
    Optional<CartModel> findByClientId(UUID clientId);

    /** Crée ou met à jour le panier du client */
    CartModel save(CartModel cart);

    void deleteByClientId(UUID clientId);
}
