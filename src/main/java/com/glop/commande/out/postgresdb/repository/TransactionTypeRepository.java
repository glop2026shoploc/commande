package com.glop.commande.out.postgresdb.repository;

import com.glop.commande.out.postgresdb.entity.TransactionTypeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TransactionTypeRepository extends JpaRepository<TransactionTypeEntity, UUID> {
    TransactionTypeEntity findByName(String name);
}
