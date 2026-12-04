package com.glop.commande.domain.service;

import com.glop.commande.domain.model.WalletModel;
import com.glop.commande.domain.port.in.WalletPortIn;
import com.glop.commande.domain.port.out.WalletPortOut;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalletService implements WalletPortIn {
    private final WalletPortOut walletPortOut;

    @Override
    public WalletModel getWallet(UUID clientId) {
        WalletModel wallet = walletPortOut.findByClientId(clientId);
        if (wallet == null) {
            return new WalletModel(clientId, BigDecimal.ZERO);
        }
        return wallet;
    }
}
