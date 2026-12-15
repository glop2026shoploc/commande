package com.glop.commande.domain.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Getter
public class CartException extends RuntimeException {
    private final HttpStatus status;
    private final String code;

    public CartException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public static CartException productNotFound() {
        return new CartException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Ce produit n'est pas vendu par ce commerçant.");
    }

    public static CartException productUnavailable(String productName, int stock) {
        String message = stock <= 0
                ? productName + " n'est plus disponible."
                : "Il ne reste que " + stock + " " + productName + " en stock.";
        return new CartException(HttpStatus.CONFLICT, "PRODUCT_UNAVAILABLE", message);
    }

    public static CartException otherShop() {
        return new CartException(HttpStatus.CONFLICT, "CART_OTHER_SHOP",
                "Votre panier contient déjà des articles d'un autre commerçant. Videz-le pour commander ici.");
    }

    public static CartException itemNotFound() {
        return new CartException(HttpStatus.NOT_FOUND, "CART_ITEM_NOT_FOUND", "Cet article n'est pas dans votre panier.");
    }

    public static CartException invalidRequest(String message) {
        return new CartException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", message);
    }

    public static CartException catalogueUnavailable() {
        return new CartException(HttpStatus.SERVICE_UNAVAILABLE, "CATALOGUE_UNAVAILABLE",
                "Impossible de vérifier la disponibilité des articles pour le moment.");
    }

    public static CartException emptyCart() {
        return new CartException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Votre panier est vide.");
    }

    public static CartException notPayableWithPoints(String productName) {
        return new CartException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST",
                productName + " ne peut pas être payé en points.");
    }

    public static CartException notEnoughWallet(BigDecimal balance, BigDecimal total) {
        return new CartException(HttpStatus.CONFLICT, "NOT_ENOUGH_WALLET",
                "Solde insuffisant : vous avez " + euros(balance) + " sur les " + euros(total) + " nécessaires.");
    }

    public static CartException notEnoughPoints(int balance, int points) {
        return new CartException(HttpStatus.CONFLICT, "NOT_ENOUGH_POINTS",
                "Solde insuffisant : vous avez " + balance + " pts sur les " + points + " pts nécessaires.");
    }

    /** Le service fidelity a refusé le débit (solde modifié entre la vérification et le paiement). */
    public static CartException pointsRefused() {
        return new CartException(HttpStatus.CONFLICT, "NOT_ENOUGH_POINTS",
                "Votre solde de points ne suffit plus pour cette commande.");
    }

    public static CartException fidelityUnavailable() {
        return new CartException(HttpStatus.SERVICE_UNAVAILABLE, "FIDELITY_UNAVAILABLE",
                "Le service de fidélité est indisponible, réessayez dans quelques instants.");
    }

    private static String euros(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " €";
    }
}
