package com.glop.commande.domain.service;

import com.glop.commande.domain.model.WalletModel;
import com.glop.commande.domain.port.in.WalletPortIn;
import com.glop.commande.domain.port.out.WalletPortOut;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalletService implements WalletPortIn {
    private static final BigDecimal MAX_BALANCE = new BigDecimal("200");

    private final WalletPortOut walletPortOut;

    @Override
    public WalletModel getWallet(UUID clientId) {
        WalletModel wallet = walletPortOut.findByClientId(clientId);
        if (wallet == null) {
            return new WalletModel(clientId, BigDecimal.ZERO);
        }
        return wallet;
    }

    @Override
    @Transactional
    public WalletModel rechargeWallet(UUID clientId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le montant doit être supérieur à 0.");
        }
        WalletModel wallet = getWallet(clientId);
        BigDecimal newBalance = wallet.getBalance().add(amount);
        if (newBalance.compareTo(MAX_BALANCE) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le solde du portefeuille ne peut pas dépasser 200 €.");
        }
        wallet.setBalance(newBalance);
        return walletPortOut.save(wallet);
    }
}
