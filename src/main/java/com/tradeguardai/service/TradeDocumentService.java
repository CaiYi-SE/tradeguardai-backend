package com.tradeguardai.service;

import com.tradeguardai.entity.Shipment;
import com.tradeguardai.entity.TradeDocument;
import com.tradeguardai.repository.ShipmentRepository;
import com.tradeguardai.repository.TradeDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TradeDocumentService {

    private final TradeDocumentRepository tradeDocumentRepository;
    private final ShipmentRepository shipmentRepository;

    @Value("${supabase.url}")
    private String supabaseUrl;

    @Value("${supabase.key}")
    private String supabaseKey;

    @Value("${supabase.bucket}")
    private String bucket;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    // Retrieve all documents associated with the specified shipment.
    public List<TradeDocument> getDocumentsByShipment(String shipmentId) {
        return tradeDocumentRepository.findByShipmentShipmentId(shipmentId);
    }

    public List<TradeDocument> uploadDocuments(String shipmentId, List<MultipartFile> files) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new RuntimeException("Shipment not found: " + shipmentId));

        List<TradeDocument> savedDocs = new ArrayList<>();

        // Find the highest existing D### number so IDs are NEVER reused after deletion
        int maxNumber = tradeDocumentRepository.findAll().stream()
                .map(TradeDocument::getDocumentId)
                .filter(id -> id != null && id.matches("D\\d+"))
                .mapToInt(id -> Integer.parseInt(id.substring(1)))
                .max()
                .orElse(0);

        // Process and upload each selected file individually.
        for (MultipartFile file : files) {
            if (file.isEmpty()) continue;
            // Generate a unique document ID and a safe storage filename.
            maxNumber++;
            String documentId = String.format("D%03d", maxNumber);
            String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document";
            String safeName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
            String ext = originalName.contains(".")
                    ? originalName.substring(originalName.lastIndexOf(".") + 1).toUpperCase()
                    : "PDF";

            // Upload the physical file to Supabase Storage.
            String publicUrl = uploadToSupabase(shipmentId, documentId + "_" + safeName, file);

            // Create a metadata record for the uploaded file.
            TradeDocument doc = new TradeDocument();
            doc.setDocumentId(documentId);
            doc.setShipment(shipment);
            doc.setDocumentType("Pending Classification");
            doc.setFileName(originalName);
            doc.setFilePath(publicUrl);
            doc.setFileFormat(ext);
            doc.setFileSize((int) file.getSize());
            doc.setUploadStatus("Uploaded");

            // Save the document metadata in MySQL.
            savedDocs.add(tradeDocumentRepository.save(doc));
        }
        return savedDocs;
    }

    private String uploadToSupabase(String shipmentId, String storedFileName, MultipartFile file) {
        try {
            String objectPath = shipmentId + "/" + storedFileName;
            String uploadUrl = supabaseUrl + "/storage/v1/object/" + bucket + "/" + objectPath;

            String contentType = file.getContentType() != null
                    ? file.getContentType()
                    : "application/octet-stream";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(uploadUrl))
                    .header("Authorization", "Bearer " + supabaseKey)
                    .header("apikey", supabaseKey)
                    .header("Content-Type", contentType)
                    .header("x-upsert", "true")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(file.getBytes()))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RuntimeException("Supabase upload failed: " + response.body());
            }

            return supabaseUrl + "/storage/v1/object/public/" + bucket + "/" + objectPath;
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload file to Supabase: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void deleteDocuments(String shipmentId, List<String> documentIds) {
        if (documentIds == null || documentIds.isEmpty()) {
            throw new RuntimeException("No documents selected for deletion.");
        }

        List<TradeDocument> docs = tradeDocumentRepository.findAllById(documentIds);

        for (TradeDocument doc : docs) {
            if (!doc.getShipment().getShipmentId().equals(shipmentId)) {
                continue;
            }
            // 1. Delete physical file from Supabase Storage
            deleteFromSupabase(doc.getFilePath());
            // 2. Delete metadata record from MySQL
            tradeDocumentRepository.delete(doc);
        }
    }

    private void deleteFromSupabase(String publicUrl) {
        try {
            String marker = "/storage/v1/object/public/" + bucket + "/";
            int idx = publicUrl.indexOf(marker);
            if (idx == -1) return;

            String objectPath = publicUrl.substring(idx + marker.length());
            String deleteUrl = supabaseUrl + "/storage/v1/object/" + bucket + "/" + objectPath;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(deleteUrl))
                    .header("Authorization", "Bearer " + supabaseKey)
                    .header("apikey", supabaseKey)
                    .DELETE()
                    .build();

            httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            System.err.println("Warning: could not delete file from Supabase: " + e.getMessage());
        }
    }

    @Transactional
    public List<TradeDocument> replaceDocuments(
            String shipmentId,
            List<String> documentIds,
            List<MultipartFile> files) {

        if (documentIds == null || documentIds.isEmpty()) {
            throw new RuntimeException("No documents selected to replace.");
        }
        if (files == null || files.size() != documentIds.size()) {
            throw new RuntimeException(
                    "File count mismatch: you selected " + documentIds.size()
                            + " document(s) to replace, so you must upload exactly "
                            + documentIds.size() + " file(s)."
            );
        }

        List<TradeDocument> updatedDocs = new ArrayList<>();

        for (int i = 0; i < documentIds.size(); i++) {
            String docId = documentIds.get(i);
            MultipartFile newFile = files.get(i);

            if (newFile.isEmpty()) {
                throw new RuntimeException("One of the uploaded files is empty.");
            }

            TradeDocument doc = tradeDocumentRepository.findById(docId)
                    .orElseThrow(() -> new RuntimeException("Document not found: " + docId));

            if (!doc.getShipment().getShipmentId().equals(shipmentId)) {
                throw new RuntimeException("Document " + docId + " does not belong to shipment " + shipmentId);
            }

            // 1. Delete old file from Supabase Storage
            deleteFromSupabase(doc.getFilePath());

            // 2. Upload new file to Supabase Storage (reusing the same documentId)
            String originalName = newFile.getOriginalFilename() != null ? newFile.getOriginalFilename() : "document";
            String safeName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
            String ext = originalName.contains(".")
                    ? originalName.substring(originalName.lastIndexOf(".") + 1).toUpperCase()
                    : "PDF";

            // Reuse the existing document ID when replacing a file.
            String newPublicUrl = uploadToSupabase(shipmentId, docId + "_" + safeName, newFile);

            // 3. Update existing MySQL record
            doc.setDocumentType("Pending Classification");
            doc.setFileName(originalName);
            doc.setFilePath(newPublicUrl);
            doc.setFileFormat(ext);
            doc.setFileSize((int) newFile.getSize());
            doc.setUploadStatus("Uploaded");

            updatedDocs.add(tradeDocumentRepository.save(doc));
        }

        return updatedDocs;
    }

}
