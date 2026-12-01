package com.glop.commande.out.postgresdb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "wallet")
@Getter
@Setter
public class WalletEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "wallet_id")
    private UUID walletId;

    @Column(name = "client_id", nullable = false, unique = true)
    private UUID clientId;

    @Column(name = "balance", nullable = false, precision = 10, scale = 2)
    private BigDecimal balance;
}
