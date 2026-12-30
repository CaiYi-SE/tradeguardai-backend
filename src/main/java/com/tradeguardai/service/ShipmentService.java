package com.tradeguardai.service;

import com.tradeguardai.entity.Shipment;
import com.tradeguardai.entity.User;
import com.tradeguardai.repository.ShipmentRepository;
import com.tradeguardai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Service class responsible for shipment-related business logic.
 */
@Service
@RequiredArgsConstructor
public class ShipmentService {

    private static final ZoneId MY_ZONE = ZoneId.of("Asia/Kuala_Lumpur");
    private static final DateTimeFormatter YEAR_MONTH_FORMAT = DateTimeFormatter.ofPattern("yyMM");
    private static final int MAX_DESCRIPTION_LENGTH = 300;

    private final ShipmentRepository shipmentRepository;
    private final UserRepository userRepository;

    // Retrieve all shipments, ordered by creation date in descending order.
    public List<Shipment> getAllShipments() {
        return shipmentRepository.findAllByOrderByCreatedAtDesc();
    }

    // Generate the next shipment ID based on shipment type and the current year and month (MYT).
    public String getNextShipmentId(String shipmentType) {
        String prefixType = "K2".equalsIgnoreCase(shipmentType) ? "K2" : "K1";
        String yearMonth = LocalDateTime.now(MY_ZONE).format(YEAR_MONTH_FORMAT);
        String prefix = String.format("%s-%s-", prefixType, yearMonth);
        // Count existing shipments with the same prefix to determine the next sequence number.
        long nextNum = shipmentRepository.countByShipmentIdStartingWith(prefix) + 1;
        return String.format("%s%04d", prefix, nextNum);
    }

    @Transactional
    public Shipment createShipment(String userId, String shipmentType, String shipmentReference, String shipmentDescription) {
        if (userId == null || userId.isBlank()) {
            throw new RuntimeException("User ID is required.");
        }

        String cleanRef = cleanReference(shipmentReference);
        String cleanDesc = cleanDescription(shipmentDescription);

        // Retrieve the user who is creating the shipment.
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String generatedId = getNextShipmentId(shipmentType);

        Shipment shipment = new Shipment();
        shipment.setShipmentId(generatedId);
        shipment.setUser(user);
        shipment.setShipmentReference(cleanRef);
        shipment.setShipmentDescription(cleanDesc);
        shipment.setCreatedAt(LocalDateTime.now(MY_ZONE));

        return shipmentRepository.save(shipment);
    }

    @Transactional
    public Shipment updateShipment(String shipmentId, String shipmentReference, String shipmentDescription) {
        String cleanRef = cleanReference(shipmentReference);
        String cleanDesc = cleanDescription(shipmentDescription);

        // Retrieve the existing shipment record to update.
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new RuntimeException("Shipment not found: " + shipmentId));

        shipment.setShipmentReference(cleanRef);
        shipment.setShipmentDescription(cleanDesc);

        return shipmentRepository.save(shipment);
    }

    // ================= Helper Methods =================

    private String cleanReference(String shipmentReference) {
        String cleanRef = shipmentReference == null ? "" : shipmentReference.trim();
        if (cleanRef.isEmpty()) {
            throw new RuntimeException("Shipment reference is required.");
        }
        return cleanRef;
    }

    private String cleanDescription(String shipmentDescription) {
        String cleanDesc = (shipmentDescription == null || shipmentDescription.trim().isEmpty())
                ? null
                : shipmentDescription.trim();
        if (cleanDesc != null && cleanDesc.length() > MAX_DESCRIPTION_LENGTH) {
            throw new RuntimeException(
                    "Shipment description must be " + MAX_DESCRIPTION_LENGTH + " characters or fewer."
            );
        }
        return cleanDesc;
    }
}
