package com.glop.commande.out.postgresdb.repository;

import com.glop.commande.out.postgresdb.entity.OrderLineEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderLineRepository extends JpaRepository<OrderLineEntity, UUID> {
}
