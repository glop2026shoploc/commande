package com.glop.commande.domain.port.in;

import com.glop.commande.domain.model.CartModel;
import com.glop.commande.domain.model.CheckoutModel;
import com.glop.commande.domain.model.PaymentMode;

import java.util.UUID;

public interface CartPortIn {
    /** Panier du client, avec la disponibilité de chaque article à jour. */
    CartModel getCart(UUID clientId);

    /** Ajoute {@code quantity} exemplaires du produit */
    CartModel addItem(UUID clientId, UUID shopId, UUID productId, int quantity);

    /** Fixe la quantité d'un article, si on met 0 le retire du panier. */
    CartModel updateQuantity(UUID clientId, UUID productId, int quantity);

    CartModel removeItem(UUID clientId, UUID productId);

    void clearCart(UUID clientId);

    CheckoutModel checkout(UUID clientId, PaymentMode paymentMode);

}
