package com.glop.commande.domain.exception;

import org.springframework.http.HttpStatus;

public class QrCodeGenerationException extends RuntimeException {
    public QrCodeGenerationException(String message) {
        super(message);
    }
    public QrCodeGenerationException() {
        super("Une erreur est survenue lors de la génération du qrcode.");
    }
}
