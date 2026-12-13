package com.glop.commande.domain.service;

import com.glop.commande.domain.exception.OrderNotFoundExcpetion;
import com.glop.commande.domain.exception.QrCodeGenerationException;
import com.glop.commande.domain.model.OrderModel;
import com.glop.commande.domain.model.OrderStatus;
import com.glop.commande.domain.port.in.OrderPortIn;
import com.glop.commande.domain.port.out.BarCodePortOut;
import com.glop.commande.domain.port.out.OrderPortOut;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService implements OrderPortIn {
    private final OrderPortOut orderPortOut;
    private final BarCodePortOut barCodePortOut;

    @Override
    public List<OrderModel> listClientOrders(UUID clientId) {
        return orderPortOut.findByClientId(clientId);
    }

    @Override
    public OrderModel getClientOrder(UUID clientId, UUID orderId) throws OrderNotFoundExcpetion {
        OrderModel order = orderPortOut.findByIdAndClientId(orderId, clientId);
        if (order == null || order.getStatus() == OrderStatus.CART) {
            throw new OrderNotFoundExcpetion();
        }
        return order;
    }

    @Override
    public byte[] getQrCode(UUID clientId, UUID orderId, String orderUrl) throws QrCodeGenerationException, OrderNotFoundExcpetion {
        OrderModel order = orderPortOut.findByIdAndClientId(orderId, clientId);
        if (order == null || order.getStatus() == OrderStatus.CART) {
            throw new OrderNotFoundExcpetion();
        }
        try{
            return barCodePortOut.generateBarCode(orderUrl);
        }catch (Exception e ){
            throw new QrCodeGenerationException();
        }

    }
}
