package com.glop.commande.out.postgresdb.mapper;

import com.glop.commande.domain.model.WalletModel;
import com.glop.commande.out.postgresdb.entity.WalletEntity;
import org.mapstruct.Mapper;

@Mapper
public interface WalletOutMapper {
    WalletModel toWalletModel(WalletEntity walletEntity);
}
