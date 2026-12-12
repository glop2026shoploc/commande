package com.glop.commande.domain.port.out;

import com.glop.commande.domain.model.CartModel;
import com.glop.commande.domain.model.PaymentMode;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface CartPortOut {
    Optional<CartModel> findByClientId(UUID clientId);

    /** Crée ou met à jour le panier du client */
    CartModel save(CartModel cart);

    void deleteByClientId(UUID clientId);

    UUID markAsPaid(UUID clientId, PaymentMode paymentMode, BigDecimal totalPrice, String qrToken, String pickupCode);
}
