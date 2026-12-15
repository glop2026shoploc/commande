package com.glop.commande.in.restapi.mapper;

import com.glop.commande.domain.model.WalletModel;
import com.glop.commande.in.restapi.payload.WalletPayload;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface WalletInMapper {

    @Mapping(source = "balance", target = "balance")
    WalletPayload toWalletPayload(WalletModel walletModel);
}
