package com.glop.commande.out.postgresdb.repository;

import com.glop.commande.out.postgresdb.entity.WalletEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WalletRepository extends JpaRepository<WalletEntity, UUID> {
    WalletEntity findByClientId(UUID clientId);
}
