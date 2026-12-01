package com.glop.commande.out.postgresdb.repository;

import com.glop.commande.out.postgresdb.entity.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {
}
