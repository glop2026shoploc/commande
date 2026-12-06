package com.glop.commande.out.postgresdb.mapper;

import com.glop.commande.domain.model.OrderLineModel;
import com.glop.commande.domain.model.OrderModel;
import com.glop.commande.out.postgresdb.entity.OrderEntity;
import com.glop.commande.out.postgresdb.entity.OrderLineEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderOutMapper {

    @Mapping(target = "status", source = "status.name")
    OrderModel toOrderModel(OrderEntity orderEntity);

    List<OrderModel> toOrderModels(List<OrderEntity> orderEntities);

    OrderLineModel toOrderLineModel(OrderLineEntity orderLineEntity);
}
