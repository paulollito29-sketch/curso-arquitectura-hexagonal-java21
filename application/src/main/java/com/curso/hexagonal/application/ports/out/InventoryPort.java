package com.curso.hexagonal.application.ports.out;

import com.curso.hexagonal.domain.valueobjects.ProductSku;
import com.curso.hexagonal.domain.valueobjects.Quantity;

/**
 * Puerto de Salida para interactuar con el sistema de inventario externo.
 */
public interface InventoryPort {

    boolean checkAndReserveStock(ProductSku sku, Quantity quantity);
}
