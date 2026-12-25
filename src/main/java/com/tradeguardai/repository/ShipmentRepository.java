package com.tradeguardai.repository;

import com.tradeguardai.entity.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ShipmentRepository extends JpaRepository<Shipment, String> {
    List<Shipment> findAllByOrderByCreatedAtDesc();
    long countByShipmentIdStartingWith(String prefix);
}
