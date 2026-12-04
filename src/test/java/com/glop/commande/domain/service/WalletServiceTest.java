package com.glop.commande.domain.service;

import com.glop.commande.domain.model.WalletModel;
import com.glop.commande.domain.port.out.WalletPortOut;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {
    private static final UUID CLIENT_ID = UUID.randomUUID();

    @Mock
    private WalletPortOut walletPortOut;
    @InjectMocks
    private WalletService walletService;

    @Test
    void getWalletShouldReturnTheClientWallet() {
        WalletModel wallet = new WalletModel(CLIENT_ID, new BigDecimal("42.50"));
        when(walletPortOut.findByClientId(CLIENT_ID)).thenReturn(wallet);

        assertThat(walletService.getWallet(CLIENT_ID)).isEqualTo(wallet);
    }

    @Test
    void getWalletShouldReturnZeroWhenClientHasNoWallet() {
        when(walletPortOut.findByClientId(CLIENT_ID)).thenReturn(null);

        WalletModel result = walletService.getWallet(CLIENT_ID);

        assertThat(result.getClientId()).isEqualTo(CLIENT_ID);
        assertThat(result.getBalance()).isEqualByComparingTo("0");
    }
}
