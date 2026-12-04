package com.glop.commande.in.restapi.mapper;

import com.glop.commande.domain.model.WalletModel;
import com.glop.commande.in.restapi.payload.WalletPayload;
import org.mapstruct.Mapper;

@Mapper
public interface WalletInMapper {
    WalletPayload toWalletPayload(WalletModel walletModel);
}
