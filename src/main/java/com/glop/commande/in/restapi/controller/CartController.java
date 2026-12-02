package com.glop.commande.in.restapi.controller;

import com.glop.commande.domain.exception.CartException;
import com.glop.commande.config.security.AuthenticatedUser;
import com.glop.commande.domain.port.in.CartPortIn;
import com.glop.commande.in.restapi.mapper.CartInMapper;
import com.glop.commande.in.restapi.payload.cart.AddCartItemRequest;
import com.glop.commande.in.restapi.payload.cart.CartPayload;
import com.glop.commande.in.restapi.payload.cart.UpdateCartItemRequest;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.security.RolesAllowed;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
@RolesAllowed("CLIENT")
public class CartController {

    private final CartPortIn cartPortIn;
    private final CartInMapper cartInMapper;

    @GetMapping
    @Operation(summary = "Panier du client connecté, avec la disponibilité à jour de chaque article")
    public CartPayload getCart(@AuthenticationPrincipal AuthenticatedUser user) {
        return cartInMapper.toPayload(cartPortIn.getCart(clientId(user)));
    }

    @PostMapping("/items")
    @Operation(summary = "Ajoute un article au panier",
            description = "Refusé si l'article n'est pas en stock ou si le panier contient des articles d'un autre commerçant (409).")
    public CartPayload addItem(@AuthenticationPrincipal AuthenticatedUser user, @RequestBody AddCartItemRequest request) {
        if (request.shopId() == null || request.productId() == null) {
            throw CartException.invalidRequest("Le commerçant et le produit sont obligatoires.");
        }
        int quantity = request.quantity() == null ? 1 : request.quantity();
        return cartInMapper.toPayload(cartPortIn.addItem(clientId(user), request.shopId(), request.productId(), quantity));
    }

    @PutMapping("/items/{productId}")
    @Operation(summary = "Modifie la quantité d'un article du panier (0 le retire)")
    public CartPayload updateItem(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID productId,
                                  @RequestBody UpdateCartItemRequest request) {
        if (request.quantity() == null) {
            throw CartException.invalidRequest("La quantité est obligatoire.");
        }
        return cartInMapper.toPayload(cartPortIn.updateQuantity(clientId(user), productId, request.quantity()));
    }

    @DeleteMapping("/items/{productId}")
    @Operation(summary = "Retire un article du panier")
    public CartPayload removeItem(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID productId) {
        return cartInMapper.toPayload(cartPortIn.removeItem(clientId(user), productId));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Vide le panier")
    public void clearCart(@AuthenticationPrincipal AuthenticatedUser user) {
        cartPortIn.clearCart(clientId(user));
    }

    private static UUID clientId(AuthenticatedUser user) {
        if (user == null || user.clientId() == null) {
            throw new AccessDeniedException("Seul un client peut avoir un panier.");
        }
        return user.clientId();
    }
}
