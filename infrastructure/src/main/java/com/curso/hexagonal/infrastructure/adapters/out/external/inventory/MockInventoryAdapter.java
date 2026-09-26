package com.curso.hexagonal.infrastructure.adapters.out.external.inventory;

import com.curso.hexagonal.application.ports.out.InventoryPort;
import com.curso.hexagonal.domain.valueobjects.ProductSku;
import com.curso.hexagonal.domain.valueobjects.Quantity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Adaptador Secundario (Driven Adapter) que conecta con el subsistema de inventario.
 */
public class MockInventoryAdapter implements InventoryPort {

    private static final Logger log = LoggerFactory.getLogger(MockInventoryAdapter.class);
    private final Map<String, Integer> stockWarehouse = new ConcurrentHashMap<>();

    public MockInventoryAdapter() {
        // Stock predeterminado para pruebas
        stockWarehouse.put("LAPTOP-PRO-16", 50);
        stockWarehouse.put("MOUSE-ERG-01", 120);
        stockWarehouse.put("KEY-01", 30);
        stockWarehouse.put("MONITOR-4K", 15);
    }

    @Override
    public boolean checkAndReserveStock(ProductSku sku, Quantity quantity) {
        String code = sku.value();

        if (code.startsWith("OUT-OF-STOCK") || code.startsWith("NO-STOCK")) {
            log.warn("Stock no disponible para SKU: {}", code);
            return false;
        }

        int currentStock = stockWarehouse.getOrDefault(code, 100);
        if (currentStock >= quantity.value()) {
            stockWarehouse.put(code, currentStock - quantity.value());
            log.info("Stock reservado exitosamente para SKU {}. Cantidad: {}. Remanente: {}",
                code, quantity.value(), stockWarehouse.get(code));
            return true;
        }

        log.warn("Stock insuficiente para SKU {}. Solicitado: {}, Disponible: {}",
            code, quantity.value(), currentStock);
        return false;
    }
}
