package com.glop.commande.domain.service;

import com.glop.commande.domain.exception.CartException;
import com.glop.commande.domain.model.CartLineModel;
import com.glop.commande.domain.model.CartModel;
import com.glop.commande.domain.model.CatalogueProductModel;
import com.glop.commande.domain.model.PaymentMode;
import com.glop.commande.domain.model.WalletModel;
import com.glop.commande.domain.port.out.CartPortOut;
import com.glop.commande.domain.port.out.CatalogueProductPort;
import com.glop.commande.domain.port.out.LoyaltyPortOut;
import com.glop.commande.domain.port.out.WalletPortOut;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.matches;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    private static final UUID CLIENT = UUID.randomUUID();
    private static final UUID SHOP = UUID.randomUUID();
    private static final UUID OTHER_SHOP = UUID.randomUUID();
    private static final UUID CROISSANT = UUID.randomUUID();

    @Mock
    private CartPortOut cartPortOut;
    @Mock
    private CatalogueProductPort catalogueProductPort;
    @Mock
    private WalletPortOut walletPortOut;
    @Mock
    private LoyaltyPortOut loyaltyPortOut;
    @InjectMocks
    private CartService cartService;

    private static final UUID ORDER = UUID.randomUUID();

    @Test
    void testCheckoutWithWalletDebitsWalletAndEarnsOnePointPerEuro() {
        // 3 croissants à 1,20 € = 3,60 € -> 3 points
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(3)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissantWithPoints(12)));
        when(walletPortOut.findByClientId(CLIENT)).thenReturn(new WalletModel(CLIENT, new BigDecimal("10.00")));
        when(cartPortOut.markAsPaid(eq(CLIENT), eq(PaymentMode.WALLET), eq(new BigDecimal("3.60")), anyString(), matches("\\d{6}")))
                .thenReturn(ORDER);

        UUID orderId = cartService.checkout(CLIENT, PaymentMode.WALLET);

        assertThat(orderId).isEqualTo(ORDER);
        verify(walletPortOut).save(new WalletModel(CLIENT, new BigDecimal("6.40")));
        verify(loyaltyPortOut).earnPoints(CLIENT, SHOP, ORDER, 3);
        verify(loyaltyPortOut, never()).spendPoints(any(), any(), any(), anyInt());
    }

    @Test
    void testCheckoutWithWalletUnderOneEuroEarnsNoPoints() {
        // 1 croissant à 0,80 € -> 0 point : fidelity n'est pas appelé
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(
                new CatalogueProductModel(CROISSANT, "Croissant", new BigDecimal("0.80"), null, 10)));
        when(walletPortOut.findByClientId(CLIENT)).thenReturn(new WalletModel(CLIENT, new BigDecimal("10.00")));
        when(cartPortOut.markAsPaid(eq(CLIENT), eq(PaymentMode.WALLET), eq(new BigDecimal("0.80")), anyString(), anyString()))
                .thenReturn(ORDER);

        UUID orderId = cartService.checkout(CLIENT, PaymentMode.WALLET);

        assertThat(orderId).isEqualTo(ORDER);
        verifyNoInteractions(loyaltyPortOut);
    }

    @Test
    void testCheckoutWithWalletWhenClientHasNoWalletIsRefused() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));
        when(walletPortOut.findByClientId(CLIENT)).thenReturn(null);

        assertThatThrownBy(() -> cartService.checkout(CLIENT, PaymentMode.WALLET))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "NOT_ENOUGH_WALLET")
                .hasMessage("Solde insuffisant : vous avez 0,00 € sur les 1,20 € nécessaires.");
        verify(cartPortOut, never()).markAsPaid(any(), any(), any(), any(), any());
    }

    @Test
    void testCheckoutWithWalletSucceedsEvenWhenPointsCannotBeCredited() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(3)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));
        when(walletPortOut.findByClientId(CLIENT)).thenReturn(new WalletModel(CLIENT, new BigDecimal("10.00")));
        when(cartPortOut.markAsPaid(eq(CLIENT), eq(PaymentMode.WALLET), any(), anyString(), anyString())).thenReturn(ORDER);
        doThrow(CartException.fidelityUnavailable()).when(loyaltyPortOut).earnPoints(CLIENT, SHOP, ORDER, 3);

        UUID orderId = cartService.checkout(CLIENT, PaymentMode.WALLET);

        assertThat(orderId).isEqualTo(ORDER);
        verify(walletPortOut).save(new WalletModel(CLIENT, new BigDecimal("6.40")));
    }

    @Test
    void testCheckoutWithPointsSpendsPointsAndEarnsNothing() {
        // 3 croissants à 12 pts = 36 pts
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(3)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissantWithPoints(12)));
        when(loyaltyPortOut.getPointsBalance(CLIENT)).thenReturn(50);
        when(cartPortOut.markAsPaid(eq(CLIENT), eq(PaymentMode.POINTS), eq(BigDecimal.ZERO), anyString(), anyString()))
                .thenReturn(ORDER);

        UUID orderId = cartService.checkout(CLIENT, PaymentMode.POINTS);

        assertThat(orderId).isEqualTo(ORDER);
        verify(loyaltyPortOut).spendPoints(CLIENT, SHOP, ORDER, 36);
        verify(loyaltyPortOut, never()).earnPoints(any(), any(), any(), anyInt());
        verify(walletPortOut, never()).save(any());
    }

    @Test
    void testCheckoutWithPointsIsRefusedWhenBalanceIsTooLow() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(3)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissantWithPoints(12)));
        when(loyaltyPortOut.getPointsBalance(CLIENT)).thenReturn(20);

        assertThatThrownBy(() -> cartService.checkout(CLIENT, PaymentMode.POINTS))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "NOT_ENOUGH_POINTS")
                .hasMessageContaining("20 pts sur les 36 pts");
        verify(cartPortOut, never()).markAsPaid(any(), any(), any(), any(), any());
        verify(loyaltyPortOut, never()).spendPoints(any(), any(), any(), anyInt());
    }

    @Test
    void testCheckoutWithPointsIsRefusedWhenAProductHasNoPointsPrice() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));

        assertThatThrownBy(() -> cartService.checkout(CLIENT, PaymentMode.POINTS))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_REQUEST")
                .hasMessage("Croissant ne peut pas être payé en points.");
        verify(cartPortOut, never()).markAsPaid(any(), any(), any(), any(), any());
    }

    @Test
    void testCheckoutWithWalletIsRefusedWhenBalanceIsTooLow() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(3)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));
        when(walletPortOut.findByClientId(CLIENT)).thenReturn(null);

        assertThatThrownBy(() -> cartService.checkout(CLIENT, PaymentMode.WALLET))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "NOT_ENOUGH_WALLET")
                .hasMessageContaining("0,00 € sur les 3,60 €");
        verify(walletPortOut, never()).save(any());
        verify(cartPortOut, never()).markAsPaid(any(), any(), any(), any(), any());
    }

    @Test
    void testCheckoutIsRefusedWhenAnItemIsUnavailable() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(3)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(1)));

        assertThatThrownBy(() -> cartService.checkout(CLIENT, PaymentMode.WALLET))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "PRODUCT_UNAVAILABLE");
        verify(cartPortOut, never()).markAsPaid(any(), any(), any(), any(), any());
    }

    @Test
    void testCheckoutIsRefusedWhenCartIsEmpty() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.checkout(CLIENT, PaymentMode.WALLET))
                .isInstanceOf(CartException.class)
                .hasMessage("Votre panier est vide.");
    }

    @Test
    void testAddItemSavesCartAndComputesTotal() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.empty());
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));
        when(cartPortOut.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        CartModel cart = cartService.addItem(CLIENT, SHOP, CROISSANT, 2);

        assertThat(cart.getShopId()).isEqualTo(SHOP);
        assertThat(cart.getLines()).singleElement().extracting(CartLineModel::getQuantity).isEqualTo(2);
        assertThat(cart.total()).isEqualByComparingTo("2.40");
    }

    @Test
    void testAddingSameProductAgainIncrementsQuantity() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));
        when(cartPortOut.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        CartModel cart = cartService.addItem(CLIENT, SHOP, CROISSANT, 2);

        assertThat(cart.getLines()).singleElement().extracting(CartLineModel::getQuantity).isEqualTo(3);
    }

    @Test
    void testCannotAddOutOfStockProduct() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.empty());
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(0)));

        assertThatThrownBy(() -> cartService.addItem(CLIENT, SHOP, CROISSANT, 1))
                .isInstanceOf(CartException.class)
                .hasMessage("Croissant n'est plus disponible.");
        verify(cartPortOut, never()).save(any());
    }

    @Test
    void testCannotAddMoreThanStock() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(8)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));

        assertThatThrownBy(() -> cartService.addItem(CLIENT, SHOP, CROISSANT, 3))
                .hasMessage("Il ne reste que 10 Croissant en stock.");
    }

    @Test
    void testCannotAddProductFromAnotherShop() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));

        assertThatThrownBy(() -> cartService.addItem(CLIENT, OTHER_SHOP, UUID.randomUUID(), 1))
                .extracting("code").isEqualTo("CART_OTHER_SHOP");
    }

    @Test
    void testCannotAddProductNotSoldByTheShop() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.empty());
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));

        assertThatThrownBy(() -> cartService.addItem(CLIENT, SHOP, UUID.randomUUID(), 1))
                .extracting("code").isEqualTo("PRODUCT_NOT_FOUND");
    }

    @Test
    void testRejectsNonPositiveQuantity() {
        assertThatThrownBy(() -> cartService.addItem(CLIENT, SHOP, CROISSANT, 0))
                .extracting("code").isEqualTo("INVALID_REQUEST");
    }

    @Test
    void testGetCartFlagsItemsThatBecameUnavailableAndExcludesThemFromTotal() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(2)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(1)));

        CartModel cart = cartService.getCart(CLIENT);

        assertThat(cart.hasUnavailableItems()).isTrue();
        assertThat(cart.getLines().getFirst().getAvailableQuantity()).isEqualTo(1);
        assertThat(cart.total()).isEqualByComparingTo("0");
    }

    @Test
    void testGetCartReturnsEmptyCartWhenNothingSaved() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.empty());

        assertThat(cartService.getCart(CLIENT).isEmpty()).isTrue();
    }

    @Test
    void testUpdateQuantityAllowsDecreasingEvenWhenOutOfStock() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(3)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(1)));
        when(cartPortOut.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        CartModel cart = cartService.updateQuantity(CLIENT, CROISSANT, 1);

        assertThat(cart.hasUnavailableItems()).isFalse();
        assertThat(cart.total()).isEqualByComparingTo("1.20");
    }

    @Test
    void testUpdateQuantityRejectsIncreaseBeyondStock() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));

        assertThatThrownBy(() -> cartService.updateQuantity(CLIENT, CROISSANT, 11))
                .extracting("code").isEqualTo("PRODUCT_UNAVAILABLE");
    }

    @Test
    void testUpdateQuantityRejectsNegativeQuantity() {
        assertThatThrownBy(() -> cartService.updateQuantity(CLIENT, CROISSANT, -1))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_REQUEST")
                .hasMessage("La quantité doit être un nombre positif.");
        verifyNoInteractions(cartPortOut);
    }

    @Test
    void testUpdateQuantityToZeroRemovesTheItem() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(2)));

        CartModel cart = cartService.updateQuantity(CLIENT, CROISSANT, 0);

        assertThat(cart.isEmpty()).isTrue();
        verify(cartPortOut).deleteByClientId(CLIENT);
    }

    @Test
    void testUpdateQuantityRejectsIncreaseWhenProductLeftTheCatalogue() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of());

        assertThatThrownBy(() -> cartService.updateQuantity(CLIENT, CROISSANT, 2))
                .isInstanceOf(CartException.class)
                .hasFieldOrPropertyWithValue("code", "PRODUCT_UNAVAILABLE");
        verify(cartPortOut, never()).save(any());
    }

    @Test
    void testUpdateQuantityAllowsDecreasingWhenProductLeftTheCatalogue() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(3)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of());
        when(cartPortOut.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        CartModel cart = cartService.updateQuantity(CLIENT, CROISSANT, 1);

        assertThat(cart.getLines().getFirst().getQuantity()).isEqualTo(1);
        assertThat(cart.getLines().getFirst().isAvailable()).isFalse();
        assertThat(cart.getLines().getFirst().getAvailableQuantity()).isZero();
    }

    @Test
    void testRemovingOneItemKeepsTheOthers() {
        UUID baguette = UUID.randomUUID();
        CartModel cartWithTwoProducts = cartWithCroissants(2);
        cartWithTwoProducts.getLines().add(CartLineModel.builder()
                .productId(baguette).productName("Baguette").quantity(1).unitPrice(new BigDecimal("1.10")).build());
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithTwoProducts));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));
        when(cartPortOut.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        CartModel cart = cartService.removeItem(CLIENT, baguette);

        assertThat(cart.getLines()).extracting(CartLineModel::getProductId).containsExactly(CROISSANT);
        assertThat(cart.total()).isEqualByComparingTo("2.40");
        verify(cartPortOut, never()).deleteByClientId(any());
    }

    @Test
    void testRemovingLastItemDeletesCart() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));

        CartModel cart = cartService.removeItem(CLIENT, CROISSANT);

        assertThat(cart.isEmpty()).isTrue();
        verify(cartPortOut).deleteByClientId(CLIENT);
    }

    @Test
    void testRemovingUnknownItemFails() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.removeItem(CLIENT, CROISSANT))
                .extracting("code").isEqualTo("CART_ITEM_NOT_FOUND");
    }

    @Test
    void testClearCartDeletesIt() {
        cartService.clearCart(CLIENT);

        verify(cartPortOut).deleteByClientId(CLIENT);
    }

    private static CatalogueProductModel croissant(int stock) {
        return new CatalogueProductModel(CROISSANT, "Croissant", new BigDecimal("1.20"), null, stock);
    }

    private static CatalogueProductModel croissantWithPoints(int pointsPrice) {
        return new CatalogueProductModel(CROISSANT, "Croissant", new BigDecimal("1.20"), pointsPrice, 10);
    }

    private static CartModel cartWithCroissants(int quantity) {
        CartLineModel line = CartLineModel.builder()
                .productId(CROISSANT)
                .productName("Croissant")
                .quantity(quantity)
                .unitPrice(new BigDecimal("1.20"))
                .build();
        return CartModel.builder()
                .clientId(CLIENT)
                .shopId(SHOP)
                .lines(new ArrayList<>(List.of(line)))
                .build();
    }
}
