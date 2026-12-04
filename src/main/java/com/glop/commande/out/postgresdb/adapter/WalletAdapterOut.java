package com.glop.commande.out.postgresdb.adapter;

import com.glop.commande.domain.model.WalletModel;
import com.glop.commande.domain.port.out.WalletPortOut;
import com.glop.commande.out.postgresdb.entity.WalletEntity;
import com.glop.commande.out.postgresdb.mapper.WalletOutMapper;
import com.glop.commande.out.postgresdb.repository.WalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WalletAdapterOut implements WalletPortOut {
    private final WalletRepository walletRepository;
    private final WalletOutMapper walletOutMapper;

    @Override
    public WalletModel findByClientId(UUID clientId) {
        WalletEntity wallet = walletRepository.findByClientId(clientId);
        if (wallet == null) {
            return null;
        }
        return walletOutMapper.toWalletModel(wallet);
    }

    @Override
    public WalletModel save(WalletModel wallet) {
        WalletEntity entity = walletRepository.findByClientId(wallet.getClientId());
        if (entity == null) {
            entity = new WalletEntity();
            entity.setClientId(wallet.getClientId());
        }
        entity.setBalance(wallet.getBalance());
        return walletOutMapper.toWalletModel(walletRepository.save(entity));
    }
}
