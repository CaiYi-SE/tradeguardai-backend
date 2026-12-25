package com.tradeguardai.service;

import com.tradeguardai.entity.Shipment;
import com.tradeguardai.entity.TradeDocument;
import com.tradeguardai.repository.ShipmentRepository;
import com.tradeguardai.repository.TradeDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TradeDocumentService {

    private final TradeDocumentRepository tradeDocumentRepository;
    private final ShipmentRepository shipmentRepository;
    private final SupabaseStorageService supabaseStorageService;

    public List<TradeDocument> getDocumentsByShipment(String shipmentId) {
        return tradeDocumentRepository.findByShipmentShipmentId(shipmentId);
    }

    public List<TradeDocument> uploadDocuments(String shipmentId, List<MultipartFile> files) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new RuntimeException("Shipment not found: " + shipmentId));

        List<TradeDocument> savedDocs = new ArrayList<>();
        long currentCount = tradeDocumentRepository.count();

        for (MultipartFile file : files) {
            if (file.isEmpty()) continue;

            currentCount++;
            String documentId = String.format("D%03d", currentCount);
            String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document";
            String safeName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
            String ext = originalName.contains(".")
                    ? originalName.substring(originalName.lastIndexOf(".") + 1).toUpperCase()
                    : "PDF";

            String publicUrl = supabaseStorageService.uploadFile(shipmentId, documentId + "_" + safeName, file);

            TradeDocument doc = new TradeDocument();
            doc.setDocumentId(documentId);
            doc.setShipment(shipment);
            doc.setDocumentType(detectDocumentType(originalName));
            doc.setFileName(originalName);
            doc.setFilePath(publicUrl);
            doc.setFileFormat(ext);
            doc.setFileSize((int) file.getSize());
            doc.setUploadStatus("Uploaded");

            savedDocs.add(tradeDocumentRepository.save(doc));
        }
        return savedDocs;
    }

    private String detectDocumentType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.contains("pack") || lower.contains("pl")) return "Packing List";
        if (lower.contains("delivery") || lower.contains("do")) return "Delivery Order";
        return "Commercial Invoice";
    }
}
