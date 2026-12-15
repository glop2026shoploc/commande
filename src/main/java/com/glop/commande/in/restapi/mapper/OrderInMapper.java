package com.glop.commande.in.restapi.mapper;

import com.glop.commande.domain.model.OrderLineModel;
import com.glop.commande.domain.model.OrderModel;
import com.glop.commande.in.restapi.payload.OrderLinePayload;
import com.glop.commande.in.restapi.payload.OrderPayload;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderInMapper {

    @Mapping(source = "orderId", target = "orderId")
    @Mapping(source = "shopId", target = "shopId")
    @Mapping(source = "status", target = "status")
    @Mapping(source = "createdAt", target = "createdAt")
    @Mapping(source = "readyAt", target = "readyAt")
    @Mapping(source = "pickupDeadline", target = "pickupDeadline")
    @Mapping(source = "collectedAt", target = "collectedAt")
    @Mapping(source = "totalPrice", target = "totalPrice")
    @Mapping(source = "pickupCode", target = "pickupCode")
    @Mapping(source = "lines", target = "lines")
    OrderPayload toOrderPayload(OrderModel orderModel);

    List<OrderPayload> toOrderPayloads(List<OrderModel> orderModels);

    @Mapping(source = "orderLineId", target = "orderLineId")
    @Mapping(source = "productId", target = "productId")
    @Mapping(source = "productName", target = "productName")
    @Mapping(source = "quantity", target = "quantity")
    @Mapping(source = "paymentMode", target = "paymentMode")
    @Mapping(source = "unitPrice", target = "unitPrice")
    @Mapping(source = "unitPoints", target = "unitPoints")
    OrderLinePayload toOrderLinePayload(OrderLineModel orderLineModel);
}
