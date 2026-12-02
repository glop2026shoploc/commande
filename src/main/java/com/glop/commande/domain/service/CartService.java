package com.glop.commande.domain.service;

import com.glop.commande.domain.exception.CartException;
import com.glop.commande.domain.model.CartLineModel;
import com.glop.commande.domain.model.CartModel;
import com.glop.commande.domain.model.CatalogueProductModel;
import com.glop.commande.domain.port.in.CartPortIn;
import com.glop.commande.domain.port.out.CartPortOut;
import com.glop.commande.domain.port.out.CatalogueProductPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class CartService implements CartPortIn {

    private final CartPortOut cartPortOut;
    private final CatalogueProductPort catalogueProductPort;

    @Override
    @Transactional(readOnly = true)
    public CartModel getCart(UUID clientId) {
        CartModel cart = findCart(clientId);
        if (cart.isEmpty()) {
            return cart;
        }
        return withAvailability(cart, productsOf(cart.getShopId()));
    }

    @Override
    public CartModel addItem(UUID clientId, UUID shopId, UUID productId, int quantity) {
        if (quantity <= 0) {
            throw CartException.invalidRequest("La quantité doit être un nombre positif.");
        }
        CartModel cart = findCart(clientId);
        if (!cart.isEmpty() && !cart.getShopId().equals(shopId)) {
            throw CartException.otherShop();
        }

        Map<UUID, CatalogueProductModel> products = productsOf(shopId);
        CatalogueProductModel product = products.get(productId);
        if (product == null) {
            throw CartException.productNotFound();
        }

        int newQuantity = cart.findLine(productId).map(CartLineModel::getQuantity).orElse(0) + quantity;
        checkStock(product, newQuantity);

        cart.setShopId(shopId);
        CartLineModel line = cart.findLine(productId).orElseGet(() -> {
            CartLineModel created = CartLineModel.builder().productId(productId).build();
            cart.getLines().add(created);
            return created;
        });
        line.setQuantity(newQuantity);
        refreshFromCatalogue(line, product);

        return withAvailability(cartPortOut.save(cart), products);
    }

    @Override
    public CartModel updateQuantity(UUID clientId, UUID productId, int quantity) {
        if (quantity < 0) {
            throw CartException.invalidRequest("La quantité doit être un nombre positif.");
        }
        if (quantity == 0) {
            return removeItem(clientId, productId);
        }
        CartModel cart = findCart(clientId);
        CartLineModel line = cart.findLine(productId).orElseThrow(CartException::itemNotFound);

        Map<UUID, CatalogueProductModel> products = productsOf(cart.getShopId());
        CatalogueProductModel product = products.get(productId);
        if (quantity > line.getQuantity()) {
            if (product == null) {
                throw CartException.productUnavailable(line.getProductName(), 0);
            }
            checkStock(product, quantity);
        }
        line.setQuantity(quantity);
        if (product != null) {
            refreshFromCatalogue(line, product);
        }

        return withAvailability(cartPortOut.save(cart), products);
    }

    @Override
    public CartModel removeItem(UUID clientId, UUID productId) {
        CartModel cart = findCart(clientId);
        if (!cart.getLines().removeIf(line -> line.getProductId().equals(productId))) {
            throw CartException.itemNotFound();
        }
        if (cart.isEmpty()) {
            // Panier vide : on le supprime, le client pourra commander chez un autre commerçant
            cartPortOut.deleteByClientId(clientId);
            return CartModel.empty(clientId);
        }
        return withAvailability(cartPortOut.save(cart), productsOf(cart.getShopId()));
    }

    @Override
    public void clearCart(UUID clientId) {
        cartPortOut.deleteByClientId(clientId);
    }

    private CartModel findCart(UUID clientId) {
        return cartPortOut.findByClientId(clientId).orElseGet(() -> CartModel.empty(clientId));
    }

    private Map<UUID, CatalogueProductModel> productsOf(UUID shopId) {
        List<CatalogueProductModel> products = catalogueProductPort.getShopProducts(shopId);
        return products.stream().collect(Collectors.toMap(CatalogueProductModel::productId, Function.identity()));
    }

    private static void checkStock(CatalogueProductModel product, int wantedQuantity) {
        if (product.stock() < wantedQuantity) {
            throw CartException.productUnavailable(product.name(), product.stock());
        }
    }

    private static void refreshFromCatalogue(CartLineModel line, CatalogueProductModel product) {
        line.setProductName(product.name());
        line.setUnitPrice(product.price());
        line.setUnitPoints(product.pointsPrice());
    }

    /** Une ligne est disponible si le stock du catalogue couvre la quantité demandée. */
    private static CartModel withAvailability(CartModel cart, Map<UUID, CatalogueProductModel> products) {
        for (CartLineModel line : cart.getLines()) {
            CatalogueProductModel product = products.get(line.getProductId());
            int stock = product == null ? 0 : product.stock();
            line.setAvailableQuantity(stock);
            line.setAvailable(stock >= line.getQuantity());
            if (product != null) {
                refreshFromCatalogue(line, product);
            }
        }
        return cart;
    }
}
