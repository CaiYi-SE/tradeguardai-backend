package com.tradeguardai.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "shipment")
@Data
public class Shipment {

    @Id
    @Column(name = "shipment_id", length = 20)
    private String shipmentId;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "shipment_reference", nullable = false, length = 100)
    private String shipmentReference;

    @Column(name = "shipment_description", nullable = true, length = 300)
    private String shipmentDescription;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}