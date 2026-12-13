package com.glop.commande.domain.exception;

public class OrderNotFoundExcpetion extends RuntimeException {
    public OrderNotFoundExcpetion(String message) {
        super(message);
    }
    public OrderNotFoundExcpetion() {
        this("Commande introuvable.");
    }
}
