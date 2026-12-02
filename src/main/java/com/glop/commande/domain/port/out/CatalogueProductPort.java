package com.glop.commande.domain.port.out;

import com.glop.commande.domain.model.CatalogueProductModel;

import java.util.List;
import java.util.UUID;

public interface CatalogueProductPort {
    /** Produits vendus par le commerce, avec leur stock */
    List<CatalogueProductModel> getShopProducts(UUID shopId);
}
