package com.glop.commande.in.restapi.controller;

import com.glop.commande.config.security.AuthenticatedUser;
import com.glop.commande.domain.port.in.OrderPortIn;
import com.glop.commande.in.restapi.mapper.OrderInMapper;
import com.glop.commande.in.restapi.payload.OrderPayload;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.UUID;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.*;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderPortIn orderPortIn;
    private final OrderInMapper orderInMapper;

    @GetMapping
    @Operation(summary = "Liste les commandes du client connecté, de la plus récente à la plus ancienne")
    @PreAuthorize("hasRole('CLIENT')")
    public List<OrderPayload> listMyOrders(@AuthenticationPrincipal AuthenticatedUser user) {
        return orderInMapper.toOrderPayloads(orderPortIn.listClientOrders(user.clientId()));
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Renvoie une commande du client connecté avec ses produits")
    @PreAuthorize("hasRole('CLIENT')")
    public OrderPayload getMyOrder(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID orderId) {
        return orderInMapper.toOrderPayload(orderPortIn.getClientOrder(user.clientId(), orderId));
    }

    @GetMapping("/{orderId}/qrcode")
    @Operation(summary = "Renvoie un qrcode permettant d'avoir des infos sur la commande.")
    @PreAuthorize("hasRole('CLIENT')")
    public byte[] getMyOrderQrCode(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID orderId) throws NoSuchMethodException {
        String path = OrderController.class.getAnnotation(RequestMapping.class).value()[0]
                + OrderController.class.getMethod("getMyOrder", AuthenticatedUser.class, UUID.class)
                .getAnnotation(GetMapping.class).value()[0];

        String orderUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(path)
                .buildAndExpand(orderId)
                .toUriString();

        return orderPortIn.getQrCode(user.clientId(), orderId, orderUrl);
    }
}
