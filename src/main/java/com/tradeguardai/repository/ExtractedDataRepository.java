package com.tradeguardai.repository;

import com.tradeguardai.entity.ExtractedData;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ExtractedDataRepository extends JpaRepository<ExtractedData, String> {
    List<ExtractedData> findByDocument_DocumentId(String documentId);
    Optional<ExtractedData> findByDocument_DocumentIdAndFieldName(String documentId, String fieldName);
}
