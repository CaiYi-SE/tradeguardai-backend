// DocumentAnalysisRepository.java
package com.tradeguardai.repository;

import com.tradeguardai.entity.DocumentAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DocumentAnalysisRepository extends JpaRepository<DocumentAnalysis, String> {
    Optional<DocumentAnalysis> findFirstByShipment_ShipmentIdOrderByAnalysisDateDesc(String shipmentId);
}
