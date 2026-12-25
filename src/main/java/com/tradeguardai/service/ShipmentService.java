package com.tradeguardai.service;

import com.tradeguardai.entity.Shipment;
import com.tradeguardai.entity.User;
import com.tradeguardai.repository.ShipmentRepository;
import com.tradeguardai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final UserRepository userRepository;

    public List<Shipment> getAllShipments() {
        return shipmentRepository.findAllByOrderByCreatedAtDesc();
    }

    public String getNextShipmentId(String shipmentType) {
        String prefixType = "K2".equalsIgnoreCase(shipmentType) ? "K2" : "K1";
        String yearMonth = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMM"));
        String prefix = String.format("%s-%s-", prefixType, yearMonth);
        long nextNum = shipmentRepository.countByShipmentIdStartingWith(prefix) + 1;
        return String.format("%s%04d", prefix, nextNum);
    }

    public Shipment createShipment(String userId, String shipmentType, String shipmentReference, String shipmentDescription) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String cleanRef = shipmentReference == null ? "" : shipmentReference.trim();
        String cleanDesc = (shipmentDescription == null || shipmentDescription.trim().isEmpty())
                ? null
                : shipmentDescription.trim();

        if (cleanRef.isEmpty()) {
            throw new RuntimeException("Shipment reference is required.");
        }
        if (cleanDesc != null && cleanDesc.length() > 300) {
            throw new RuntimeException("Shipment description must be 300 characters or fewer.");
        }

        String generatedId = getNextShipmentId(shipmentType);

        Shipment shipment = new Shipment();
        shipment.setShipmentId(generatedId);
        shipment.setUser(user);
        shipment.setShipmentReference(cleanRef);
        shipment.setShipmentDescription(cleanDesc);
        shipment.setCreatedAt(LocalDateTime.now());

        return shipmentRepository.save(shipment);
    }
}
