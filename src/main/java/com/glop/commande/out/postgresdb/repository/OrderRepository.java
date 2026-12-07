package com.glop.commande.out.postgresdb.repository;

import com.glop.commande.out.postgresdb.entity.OrderEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {

    @EntityGraph(attributePaths = {"status", "lines"})
    List<OrderEntity> findByClientIdOrderByCreatedAtDesc(UUID clientId);
}
