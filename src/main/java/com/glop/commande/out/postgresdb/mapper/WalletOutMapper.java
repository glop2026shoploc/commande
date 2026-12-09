package com.glop.commande.out.postgresdb.mapper;

import com.glop.commande.domain.model.WalletModel;
import com.glop.commande.out.postgresdb.entity.WalletEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface WalletOutMapper {

    @Mapping(source = "clientId", target = "clientId")
    @Mapping(source = "balance", target = "balance")
    WalletModel toWalletModel(WalletEntity walletEntity);
}
