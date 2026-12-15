package com.glop.commande.domain.service;

import com.glop.commande.domain.model.WalletModel;
import com.glop.commande.domain.port.out.WalletPortOut;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {
    private static final UUID CLIENT_ID = UUID.randomUUID();

    @Mock
    private WalletPortOut walletPortOut;
    @InjectMocks
    private WalletService walletService;

    @Test
    void testGetWalletShouldReturnTheClientWallet() {
        WalletModel wallet = new WalletModel(CLIENT_ID, new BigDecimal("42.50"));
        when(walletPortOut.findByClientId(CLIENT_ID)).thenReturn(wallet);

        assertThat(walletService.getWallet(CLIENT_ID)).isEqualTo(wallet);
    }

    @Test
    void testGetWalletShouldReturnZeroWhenClientHasNoWallet() {
        when(walletPortOut.findByClientId(CLIENT_ID)).thenReturn(null);

        WalletModel result = walletService.getWallet(CLIENT_ID);

        assertThat(result.getClientId()).isEqualTo(CLIENT_ID);
        assertThat(result.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void testRechargeWalletShouldAddTheAmountToTheBalance() {
        when(walletPortOut.findByClientId(CLIENT_ID)).thenReturn(new WalletModel(CLIENT_ID, new BigDecimal("42.50")));

        walletService.rechargeWallet(CLIENT_ID, new BigDecimal("20"));

        verify(walletPortOut).save(new WalletModel(CLIENT_ID, new BigDecimal("62.50")));
    }

    @Test
    void testRechargeWalletShouldCreateTheWalletOnFirstRecharge() {
        when(walletPortOut.findByClientId(CLIENT_ID)).thenReturn(null);

        walletService.rechargeWallet(CLIENT_ID, new BigDecimal("30"));

        verify(walletPortOut).save(new WalletModel(CLIENT_ID, new BigDecimal("30")));
    }

    @Test
    void testRechargeWalletShouldAcceptABalanceOfExactly200() {
        when(walletPortOut.findByClientId(CLIENT_ID)).thenReturn(new WalletModel(CLIENT_ID, new BigDecimal("150")));

        walletService.rechargeWallet(CLIENT_ID, new BigDecimal("50"));

        verify(walletPortOut).save(new WalletModel(CLIENT_ID, new BigDecimal("200")));
    }

    @Test
    void testRechargeWalletShouldRefuseABalanceOver200() {
        when(walletPortOut.findByClientId(CLIENT_ID)).thenReturn(new WalletModel(CLIENT_ID, new BigDecimal("150")));

        assertThatThrownBy(() -> walletService.rechargeWallet(CLIENT_ID, new BigDecimal("50.01")))
                .isInstanceOf(ResponseStatusException.class);
        verify(walletPortOut, never()).save(any());
    }

    @Test
    void testRechargeWalletShouldRefuseAZeroOrNegativeAmount() {
        assertThatThrownBy(() -> walletService.rechargeWallet(CLIENT_ID, BigDecimal.ZERO))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> walletService.rechargeWallet(CLIENT_ID, new BigDecimal("-10")))
                .isInstanceOf(ResponseStatusException.class);
        verify(walletPortOut, never()).save(any());
    }
}
