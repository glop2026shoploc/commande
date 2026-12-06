package com.glop.commande.in.restapi.mapper;

import com.glop.commande.domain.model.OrderLineModel;
import com.glop.commande.domain.model.OrderModel;
import com.glop.commande.in.restapi.payload.OrderLinePayload;
import com.glop.commande.in.restapi.payload.OrderPayload;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderInMapper {

    OrderPayload toOrderPayload(OrderModel orderModel);

    List<OrderPayload> toOrderPayloads(List<OrderModel> orderModels);

    OrderLinePayload toOrderLinePayload(OrderLineModel orderLineModel);
}
