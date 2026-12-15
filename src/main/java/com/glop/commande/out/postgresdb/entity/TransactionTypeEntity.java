package com.glop.commande.out.postgresdb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "transaction_type")
@Getter
@Setter
public class TransactionTypeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "transaction_type_id")
    private UUID transactionTypeId;

    @Column(name = "name", nullable = false, unique = true, length = 50)
    private String name;
}
