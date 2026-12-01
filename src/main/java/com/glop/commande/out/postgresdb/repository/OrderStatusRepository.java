package com.glop.commande.out.postgresdb.repository;

import com.glop.commande.out.postgresdb.entity.OrderStatusEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderStatusRepository extends JpaRepository<OrderStatusEntity, UUID> {
    OrderStatusEntity findByName(String name);
}
