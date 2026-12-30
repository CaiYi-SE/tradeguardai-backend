package com.tradeguardai.controller;

import com.tradeguardai.entity.Shipment;
import com.tradeguardai.service.ShipmentService;
import com.tradeguardai.service.TradeDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5173")
public class ShipmentController {

    private final ShipmentService shipmentService;
    private final TradeDocumentService tradeDocumentService;

    @GetMapping
    public List<Shipment> getAllShipments() {
        return shipmentService.getAllShipments();
    }

    @PostMapping
    public ResponseEntity<?> createShipment(@RequestBody Map<String, String> body) {
        try {
            Shipment created = shipmentService.createShipment(
                    body.get("userId"),
                    body.getOrDefault("shipmentType", "K1"),
                    body.get("shipmentReference"),
                    body.get("shipmentDescription")
            );
            return ResponseEntity.ok(created);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/with-documents")
    @Transactional
    public ResponseEntity<?> createShipmentWithDocuments(
            @RequestParam("userId") String userId,
            @RequestParam(value = "shipmentType", defaultValue = "K1") String shipmentType,
            @RequestParam("shipmentReference") String shipmentReference,
            @RequestParam(value = "shipmentDescription", required = false) String shipmentDescription,
            @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        try {
            // 1. Save Shipment inside the transaction
            Shipment created = shipmentService.createShipment(
                    userId, shipmentType, shipmentReference, shipmentDescription
            );

            // 2. Upload files to Supabase & save TradeDocument rows
            // If this throws an exception, @Transactional rolls back the Shipment insert!
            if (files != null && !files.isEmpty()) {
                tradeDocumentService.uploadDocuments(created.getShipmentId(), files);
            }

            return ResponseEntity.ok(created);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/next-id")
    public ResponseEntity<?> getNextShipmentId(
            @RequestParam(defaultValue = "K1") String type) {
        return ResponseEntity.ok(Map.of("nextId", shipmentService.getNextShipmentId(type)));
    }

    @PutMapping("/{shipmentId}")
    public ResponseEntity<?> updateShipment(
            @PathVariable String shipmentId,
            @RequestBody Map<String, String> body) {
        try {
            Shipment updated = shipmentService.updateShipment(
                    shipmentId,
                    body.get("shipmentReference"),
                    body.get("shipmentDescription")
            );
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}