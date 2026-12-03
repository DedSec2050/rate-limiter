package com.eshopbox.demo.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.eshopbox.demo.service.InventorySyncService;

@RestController
@RequestMapping("/api/v1/channels")
public class InventorySyncController {

    private final InventorySyncService inventorySyncService;

    public InventorySyncController(
            InventorySyncService inventorySyncService) {
        this.inventorySyncService = inventorySyncService;
    }

    @PostMapping("/{channel}/inventory-sync")
    public ResponseEntity<Map<String, String>> syncInventory(
            @PathVariable("channel") String channel) {

        boolean allowed =
                inventorySyncService.allowInventorySync(channel);

        if (!allowed) {
            return ResponseEntity
                    .status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of(
                            "channel", channel,
                            "status", "REJECTED",
                            "message", "Rate limit exceeded"
                    ));
        }

        return ResponseEntity
                .ok()
                .body(Map.of(
                        "channel", channel,
                        "status", "ACCEPTED",
                        "message", "Inventory sync request accepted"
                ));
    }
}
