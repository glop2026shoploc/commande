package com.glop.commande.in.restapi.controller;

import com.glop.commande.config.security.AuthenticatedUser;
import com.glop.commande.domain.port.in.WalletPortIn;
import com.glop.commande.in.restapi.mapper.WalletInMapper;
import com.glop.commande.in.restapi.payload.WalletPayload;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WalletController {
    private final WalletPortIn walletPortIn;
    private final WalletInMapper walletInMapper;

    @GetMapping("/wallet")
    @Operation(summary = "Solde du portefeuille du client connecté")
    @PreAuthorize("hasRole('CLIENT')")
    public WalletPayload getWallet(@AuthenticationPrincipal AuthenticatedUser user) {
        return walletInMapper.toWalletPayload(walletPortIn.getWallet(user.clientId()));
    }
}
