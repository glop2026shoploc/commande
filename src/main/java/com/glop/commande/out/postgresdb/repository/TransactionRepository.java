package com.glop.commande.out.postgresdb.repository;

import com.glop.commande.out.postgresdb.entity.TransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TransactionRepository extends JpaRepository<TransactionEntity, UUID> {
}
