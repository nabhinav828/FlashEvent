package com.flashevent.inventory.config;

import com.flashevent.inventory.service.RedisInventoryService;
import jakarta.annotation.PostConstruct;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Seeds Redis inventory for event 1 (50 seats) for load testing.
 */
@Component
@Order(1)
public class InventoryInitializer {

    private final RedisInventoryService inventoryService;

    public InventoryInitializer(RedisInventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostConstruct
    public void init() {
        inventoryService.setCapacity(1L, 50);
    }
}
