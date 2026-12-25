package com.tradeguardai.repository;

import com.tradeguardai.entity.TradeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TradeDocumentRepository extends JpaRepository<TradeDocument, String> {
    List<TradeDocument> findByShipmentShipmentId(String shipmentId);
}