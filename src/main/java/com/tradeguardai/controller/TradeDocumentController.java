package com.tradeguardai.controller;

import com.tradeguardai.entity.TradeDocument;
import com.tradeguardai.service.TradeDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shipments/{shipmentId}/documents")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5173")
public class TradeDocumentController {

    private final TradeDocumentService tradeDocumentService;

    @GetMapping
    public List<TradeDocument> getDocuments(@PathVariable String shipmentId) {
        return tradeDocumentService.getDocumentsByShipment(shipmentId);
    }

    @PostMapping
    public ResponseEntity<?> uploadDocuments(
            @PathVariable String shipmentId,
            @RequestParam("files") List<MultipartFile> files) {
        try {
            List<TradeDocument> saved = tradeDocumentService.uploadDocuments(shipmentId, files);
            return ResponseEntity.ok(saved);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping
    public ResponseEntity<?> deleteDocuments(
            @PathVariable String shipmentId,
            @RequestBody List<String> documentIds) {
        try {
            tradeDocumentService.deleteDocuments(shipmentId, documentIds);
            return ResponseEntity.ok(Map.of("message", "Documents removed successfully."));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/replace")
    public ResponseEntity<?> replaceDocuments(
            @PathVariable String shipmentId,
            @RequestParam("documentIds") List<String> documentIds,
            @RequestParam("files") List<MultipartFile> files) {
        try {
            List<TradeDocument> updated = tradeDocumentService.replaceDocuments(shipmentId, documentIds, files);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}
