package com.glop.commande.domain.service;

import com.glop.commande.domain.exception.CartException;
import com.glop.commande.domain.model.CartLineModel;
import com.glop.commande.domain.model.CartModel;
import com.glop.commande.domain.model.CatalogueProductModel;
import com.glop.commande.domain.port.out.CartPortOut;
import com.glop.commande.domain.port.out.CatalogueProductPort;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
    @InjectMocks
    private CartService cartService;

    @Test
    void addItemSavesCartAndComputesTotal() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.empty());
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));
        when(cartPortOut.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        CartModel cart = cartService.addItem(CLIENT, SHOP, CROISSANT, 2);

        assertThat(cart.getShopId()).isEqualTo(SHOP);
        assertThat(cart.getLines()).singleElement().extracting(CartLineModel::getQuantity).isEqualTo(2);
        assertThat(cart.total()).isEqualByComparingTo("2.40");
    }

    @Test
    void addingSameProductAgainIncrementsQuantity() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));
        when(cartPortOut.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        CartModel cart = cartService.addItem(CLIENT, SHOP, CROISSANT, 2);

        assertThat(cart.getLines()).singleElement().extracting(CartLineModel::getQuantity).isEqualTo(3);
    }

    @Test
    void cannotAddOutOfStockProduct() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.empty());
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(0)));

        assertThatThrownBy(() -> cartService.addItem(CLIENT, SHOP, CROISSANT, 1))
                .isInstanceOf(CartException.class)
                .hasMessage("Croissant n'est plus disponible.");
        verify(cartPortOut, never()).save(any());
    }

    @Test
    void cannotAddMoreThanStock() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(8)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));

        assertThatThrownBy(() -> cartService.addItem(CLIENT, SHOP, CROISSANT, 3))
                .hasMessage("Il ne reste que 10 Croissant en stock.");
    }

    @Test
    void cannotAddProductFromAnotherShop() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));

        assertThatThrownBy(() -> cartService.addItem(CLIENT, OTHER_SHOP, UUID.randomUUID(), 1))
                .extracting("code").isEqualTo("CART_OTHER_SHOP");
    }

    @Test
    void cannotAddProductNotSoldByTheShop() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.empty());
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));

        assertThatThrownBy(() -> cartService.addItem(CLIENT, SHOP, UUID.randomUUID(), 1))
                .extracting("code").isEqualTo("PRODUCT_NOT_FOUND");
    }

    @Test
    void rejectsNonPositiveQuantity() {
        assertThatThrownBy(() -> cartService.addItem(CLIENT, SHOP, CROISSANT, 0))
                .extracting("code").isEqualTo("INVALID_REQUEST");
    }

    @Test
    void getCartFlagsItemsThatBecameUnavailableAndExcludesThemFromTotal() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(2)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(1)));

        CartModel cart = cartService.getCart(CLIENT);

        assertThat(cart.hasUnavailableItems()).isTrue();
        assertThat(cart.getLines().getFirst().getAvailableQuantity()).isEqualTo(1);
        assertThat(cart.total()).isEqualByComparingTo("0");
    }

    @Test
    void getCartReturnsEmptyCartWhenNothingSaved() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.empty());

        assertThat(cartService.getCart(CLIENT).isEmpty()).isTrue();
    }

    @Test
    void updateQuantityAllowsDecreasingEvenWhenOutOfStock() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(3)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(1)));
        when(cartPortOut.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        CartModel cart = cartService.updateQuantity(CLIENT, CROISSANT, 1);

        assertThat(cart.hasUnavailableItems()).isFalse();
        assertThat(cart.total()).isEqualByComparingTo("1.20");
    }

    @Test
    void updateQuantityRejectsIncreaseBeyondStock() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));
        when(catalogueProductPort.getShopProducts(SHOP)).thenReturn(List.of(croissant(10)));

        assertThatThrownBy(() -> cartService.updateQuantity(CLIENT, CROISSANT, 11))
                .extracting("code").isEqualTo("PRODUCT_UNAVAILABLE");
    }

    @Test
    void removingLastItemDeletesCart() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.of(cartWithCroissants(1)));

        CartModel cart = cartService.removeItem(CLIENT, CROISSANT);

        assertThat(cart.isEmpty()).isTrue();
        verify(cartPortOut).deleteByClientId(CLIENT);
    }

    @Test
    void removingUnknownItemFails() {
        when(cartPortOut.findByClientId(CLIENT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartService.removeItem(CLIENT, CROISSANT))
                .extracting("code").isEqualTo("CART_ITEM_NOT_FOUND");
    }

    @Test
    void clearCartDeletesIt() {
        cartService.clearCart(CLIENT);

        verify(cartPortOut).deleteByClientId(CLIENT);
    }

    private static CatalogueProductModel croissant(int stock) {
        return new CatalogueProductModel(CROISSANT, "Croissant", new BigDecimal("1.20"), null, stock);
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
