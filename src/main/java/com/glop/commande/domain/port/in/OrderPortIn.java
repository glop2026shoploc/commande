package com.glop.commande.domain.port.in;

import com.glop.commande.domain.exception.OrderNotFoundExcpetion;
import com.glop.commande.domain.exception.QrCodeGenerationException;
import com.glop.commande.domain.model.OrderModel;

import java.util.List;
import java.util.UUID;

public interface OrderPortIn {
    List<OrderModel> listClientOrders(UUID clientId);

    OrderModel getClientOrder(UUID clientId, UUID orderId) throws OrderNotFoundExcpetion;

    byte[] getQrCode(UUID clientId, UUID orderId, String orderUrl) throws QrCodeGenerationException, OrderNotFoundExcpetion;
}
