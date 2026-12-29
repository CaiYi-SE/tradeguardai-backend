package com.tradeguardai.controller;

import com.tradeguardai.service.ExtractedDataService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/shipments/{shipmentId}/documents/{documentId}/extract")
@CrossOrigin(origins = "http://localhost:5173")
public class ExtractedDataController {

    private final ExtractedDataService extractedDataService;

    public ExtractedDataController(ExtractedDataService extractedDataService) {
        this.extractedDataService = extractedDataService;
    }

    @GetMapping
    public ResponseEntity<?> getExtracted(@PathVariable String documentId) {
        try {
            return ResponseEntity.ok(extractedDataService.getExtractedFields(documentId));
        } catch (Exception e) {
            e.printStackTrace();
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            return ResponseEntity.internalServerError().body(Map.of("message", msg));
        }
    }

    @PutMapping
    public ResponseEntity<?> saveExtracted(
            @PathVariable String shipmentId,
            @PathVariable String documentId,
            @RequestBody List<Map<String, Object>> fields) {
        try {
            return ResponseEntity.ok(
                    extractedDataService.saveExtractedFields(shipmentId, documentId, fields)
            );
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/run")
    public ResponseEntity<?> runOcr(
            @PathVariable String shipmentId,
            @PathVariable String documentId) {
        try {
            return ResponseEntity.ok(extractedDataService.runOcrExtraction(shipmentId, documentId));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "OCR extraction failed: " + e.getMessage()));
        }
    }
}
