package com.flashevent.inventory.api;

import com.flashevent.inventory.service.RedisInventoryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final RedisInventoryService inventoryService;

    public InventoryController(RedisInventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/reserve")
    public ResponseEntity<InventoryResponse> reserve(@Valid @RequestBody ReserveRequest request) {
        boolean ok = inventoryService.reserve(request.getEventId(), request.getQuantity());
        if (ok) {
            Integer remaining = inventoryService.getAvailable(request.getEventId());
            return ResponseEntity.ok(InventoryResponse.ok(remaining != null ? remaining : 0));
        }
        return ResponseEntity.ok(InventoryResponse.failed("Insufficient inventory"));
    }

    @PostMapping("/release")
    public ResponseEntity<InventoryResponse> release(@Valid @RequestBody ReleaseRequest request) {
        inventoryService.release(request.getEventId(), request.getQuantity());
        Integer remaining = inventoryService.getAvailable(request.getEventId());
        return ResponseEntity.ok(InventoryResponse.ok(remaining != null ? remaining : 0));
    }

    @GetMapping("/available/{eventId}")
    public ResponseEntity<InventoryResponse> available(@PathVariable Long eventId) {
        Integer available = inventoryService.getAvailable(eventId);
        if (available == null) {
            return ResponseEntity.ok(InventoryResponse.failed("Event not found"));
        }
        InventoryResponse r = new InventoryResponse();
        r.setSuccess(true);
        r.setRemaining(available);
        return ResponseEntity.ok(r);
    }

    /** Admin: set initial capacity for an event (e.g. 50 seats). */
    @PostMapping("/init")
    public ResponseEntity<InventoryResponse> init(@RequestParam Long eventId, @RequestParam int totalSeats) {
        inventoryService.setCapacity(eventId, totalSeats);
        return ResponseEntity.ok(InventoryResponse.ok(totalSeats));
    }
}
