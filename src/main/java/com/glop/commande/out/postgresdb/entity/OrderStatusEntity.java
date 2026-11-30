package com.glop.commande.out.postgresdb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "order_status")
@Getter
@Setter
public class OrderStatusEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "order_status_id")
    private UUID orderStatusId;

    @Column(name = "name", nullable = false, unique = true, length = 50)
    private String name;
}
