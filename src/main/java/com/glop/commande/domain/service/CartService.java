package com.glop.commande.domain.service;

import com.glop.commande.domain.exception.CartException;
import com.glop.commande.domain.model.CartLineModel;
import com.glop.commande.domain.model.CartModel;
import com.glop.commande.domain.model.CatalogueProductModel;
import com.glop.commande.domain.model.PaymentMode;
import com.glop.commande.domain.model.WalletModel;
import com.glop.commande.domain.port.in.CartPortIn;
import com.glop.commande.domain.port.out.CartPortOut;
import com.glop.commande.domain.port.out.CatalogueProductPort;
import com.glop.commande.domain.port.out.LoyaltyPortOut;
import com.glop.commande.domain.port.out.WalletPortOut;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class CartService implements CartPortIn {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final CartPortOut cartPortOut;
    private final CatalogueProductPort catalogueProductPort;
    private final WalletPortOut walletPortOut;
    private final LoyaltyPortOut loyaltyPortOut;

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

    @Override
    public UUID checkout(UUID clientId, PaymentMode paymentMode) {
        CartModel cart = findCart(clientId);
        if (cart.isEmpty()) {
            throw CartException.emptyCart();
        }
        withAvailability(cart, productsOf(cart.getShopId()));
        for (CartLineModel line : cart.getLines()) {
            if (!line.isAvailable()) {
                throw CartException.productUnavailable(line.getProductName(), line.getAvailableQuantity());
            }
        }
        // Les prix viennent d'être relus dans le catalogue : la commande garde ceux qui sont payés
        cartPortOut.save(cart);

        return paymentMode == PaymentMode.POINTS ? payWithPoints(cart) : payWithWallet(cart);
    }

    private UUID payWithWallet(CartModel cart) {
        BigDecimal total = cart.total();
        WalletModel wallet = Optional.ofNullable(walletPortOut.findByClientId(cart.getClientId()))
                .orElseGet(() -> new WalletModel(cart.getClientId(), BigDecimal.ZERO));
        if (wallet.getBalance().compareTo(total) < 0) {
            throw CartException.notEnoughWallet(wallet.getBalance(), total);
        }
        wallet.setBalance(wallet.getBalance().subtract(total));
        walletPortOut.save(wallet);

        UUID orderId = markAsPaid(cart, PaymentMode.WALLET, total);
        int earnedPoints = earnedPoints(total);
        if (earnedPoints > 0) {
            try {
                loyaltyPortOut.earnPoints(cart.getClientId(), cart.getShopId(), orderId, earnedPoints);
            } catch (CartException e) {
                // Le crédit des points ne bloque pas le paiement : la commande est payée quand même
                log.warn("Points non crédités pour la commande {} ({} pts) : {}", orderId, earnedPoints, e.getMessage());
            }
        }
        return orderId;
    }

    private UUID payWithPoints(CartModel cart) {
        int points = 0;
        for (CartLineModel line : cart.getLines()) {
            if (line.getUnitPoints() == null) {
                throw CartException.notPayableWithPoints(line.getProductName());
            }
            points += line.getUnitPoints() * line.getQuantity();
        }
        int balance = loyaltyPortOut.getPointsBalance(cart.getClientId());
        if (balance < points) {
            throw CartException.notEnoughPoints(balance, points);
        }

        UUID orderId = markAsPaid(cart, PaymentMode.POINTS, BigDecimal.ZERO);
        // Appel distant en dernier : s'il échoue, la transaction annule le paiement
        loyaltyPortOut.spendPoints(cart.getClientId(), cart.getShopId(), orderId, points);
        return orderId;
    }

    private UUID markAsPaid(CartModel cart, PaymentMode paymentMode, BigDecimal paidAmount) {
        String qrToken = UUID.randomUUID().toString();
        String pickupCode = String.format("%06d", RANDOM.nextInt(1_000_000));
        return cartPortOut.markAsPaid(cart.getClientId(), paymentMode, paidAmount, qrToken, pickupCode);
    }

    private static int earnedPoints(BigDecimal paidAmount) {
        return paidAmount.setScale(0, RoundingMode.DOWN).intValue();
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
