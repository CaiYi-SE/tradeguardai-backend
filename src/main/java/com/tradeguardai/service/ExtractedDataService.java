package com.tradeguardai.service;

import com.tradeguardai.entity.*;
import com.tradeguardai.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.*;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ExtractedDataService {

    private final ShipmentRepository shipmentRepository;
    private final TradeDocumentRepository tradeDocumentRepository;
    private final DocumentAnalysisRepository analysisRepository;
    private final ExtractedDataRepository extractedDataRepository;

    // Only ONE constructor — Spring automatically autowires this!
    public ExtractedDataService(
            ShipmentRepository shipmentRepository,
            TradeDocumentRepository tradeDocumentRepository,
            DocumentAnalysisRepository analysisRepository,
            ExtractedDataRepository extractedDataRepository) {
        this.shipmentRepository = shipmentRepository;
        this.tradeDocumentRepository = tradeDocumentRepository;
        this.analysisRepository = analysisRepository;
        this.extractedDataRepository = extractedDataRepository;
    }



    private String nextAnalysisId() {
        int max = analysisRepository.findAll().stream()
                .map(DocumentAnalysis::getAnalysisId)
                .filter(id -> id != null && id.matches("A\\d+"))
                .mapToInt(id -> Integer.parseInt(id.substring(1)))
                .max()
                .orElse(0);
        return String.format("A%03d", max + 1);
    }

    private int getMaxExtractedId() {
        return extractedDataRepository.findAll().stream()
                .map(ExtractedData::getExtractedDataId)
                .filter(id -> id != null && id.matches("E\\d+"))
                .mapToInt(id -> Integer.parseInt(id.substring(1)))
                .max()
                .orElse(0);
    }

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<Map<String, Object>> getExtractedFields(String documentId) {

        List<ExtractedData> rows =
                extractedDataRepository.findByDocument_DocumentId(documentId);

        List<Map<String, Object>> result = new ArrayList<>();

        for (ExtractedData row : rows) {

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("fieldName", row.getFieldName());
            item.put("fieldValue",
                    row.getFieldValue() != null ? row.getFieldValue() : "");

            if (row.getBoundingBox() != null && !row.getBoundingBox().isBlank()) {
                try {
                    item.put(
                            "bbox",
                            objectMapper.readValue(row.getBoundingBox(), Map.class)
                    );
                } catch (Exception e) {
                    item.put("bbox", null);
                }
            } else {
                item.put("bbox", null);
            }

            result.add(item);
        }

        return result;
    }


    @Transactional
    public List<Map<String, Object>> saveExtractedFields(
            String shipmentId,
            String documentId,
            List<Map<String, Object>> fields) {

        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() ->
                        new RuntimeException("Shipment not found: " + shipmentId));

        TradeDocument doc = tradeDocumentRepository.findById(documentId)
                .orElseThrow(() ->
                        new RuntimeException("Document not found: " + documentId));

        DocumentAnalysis analysis = analysisRepository
                .findFirstByShipment_ShipmentIdOrderByAnalysisDateDesc(shipmentId)
                .orElseGet(() -> {
                    DocumentAnalysis a = new DocumentAnalysis();
                    a.setAnalysisId(nextAnalysisId());
                    a.setShipment(shipment);
                    a.setAnalysisDate(LocalDateTime.now());
                    a.setAnalysisStatus("In Progress");
                    a.setSummary("Document extraction in progress.");

                    return analysisRepository.save(a);
                });

        // Collect incoming field names
        Set<String> incomingNames = new HashSet<>();

        for (Map<String, Object> field : fields) {

            String name = field.get("fieldName") != null
                    ? field.get("fieldName").toString().trim()
                    : "";

            if (!name.isEmpty()) {
                incomingNames.add(name);
            }
        }

        // Remove fields that no longer exist in the OCR result
        List<ExtractedData> existingRows =
                extractedDataRepository.findByDocument_DocumentId(documentId);

        for (ExtractedData row : existingRows) {

            if (!incomingNames.contains(row.getFieldName())) {
                extractedDataRepository.delete(row);
            }
        }

        int maxNum = getMaxExtractedId();

        // Save extracted fields
        for (Map<String, Object> item : fields) {

            String fieldName = item.get("fieldName") != null
                    ? item.get("fieldName").toString().trim()
                    : "";

            String fieldValue = item.get("fieldValue") != null
                    ? item.get("fieldValue").toString().trim()
                    : "";

            if (fieldName.isEmpty()) {
                continue;
            }

            String bboxJson = null;

            if (item.get("bbox") != null) {
                try {
                    bboxJson = objectMapper.writeValueAsString(item.get("bbox"));
                } catch (Exception e) {
                    bboxJson = null;
                }
            }

            Optional<ExtractedData> existing =
                    extractedDataRepository
                            .findByDocument_DocumentIdAndFieldName(
                                    documentId, fieldName
                            );

            if (existing.isPresent()) {

                ExtractedData row = existing.get();

                row.setFieldValue(fieldValue);

                if (bboxJson != null) {
                    row.setBoundingBox(bboxJson);
                }

                extractedDataRepository.save(row);

            } else {

                maxNum++;

                ExtractedData row = new ExtractedData();

                row.setExtractedDataId(
                        String.format("E%03d", maxNum)
                );

                row.setAnalysis(analysis);
                row.setDocument(doc);
                row.setFieldName(fieldName);
                row.setFieldValue(fieldValue);
                row.setBoundingBox(bboxJson);

                extractedDataRepository.save(row);
            }
        }

        return getExtractedFields(documentId);
    }


    @Transactional
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> runOcrExtraction(
            String shipmentId,
            String documentId) {

        TradeDocument doc = tradeDocumentRepository.findById(documentId)
                .orElseThrow(() ->
                        new RuntimeException("Document not found: " + documentId));

        RestClient restClient = RestClient.create();

        Map<String, String> requestBody = new HashMap<>();

        requestBody.put("fileUrl", doc.getFilePath());

        requestBody.put(
                "fileFormat",
                doc.getFileFormat() != null
                        ? doc.getFileFormat()
                        : "PDF"
        );

        Map<String, Object> ocrResult = restClient.post()
                .uri("http://localhost:8000/extract")
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        if (ocrResult == null || !ocrResult.containsKey("fields")) {
            throw new RuntimeException(
                    "OCR service returned no extracted fields."
            );
        }

        List<Map<String, Object>> dynamicFields =
                (List<Map<String, Object>>) ocrResult.get("fields");

        return saveExtractedFields(
                shipmentId,
                documentId,
                dynamicFields != null ? dynamicFields : List.of()
        );
    }
}
